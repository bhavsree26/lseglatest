package com.lseg.publisher.messaging;

import com.lseg.publisher.domain.BasketPriceMessage;
import com.lseg.publisher.service.PricePublicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.LongAdder;

/**
 * One FIFO queue + one virtual thread; backlog counter tracks depth without O(n) gauge walks.
 */
final class BasketLane {

    private static final Logger log = LoggerFactory.getLogger(BasketLane.class);
    private static final int LANE_POLL_TIMEOUT_MS = 500;

    private final String basketName;
    private final BlockingQueue<BasketPriceMessage> queue = new LinkedBlockingQueue<>();
    private final Thread worker;
    private final PricePublicationService publicationService;
    private final AtomicBoolean running;
    private final LongAdder backlogCounter;

    BasketLane(
            String basketName,
            PricePublicationService publicationService,
            AtomicBoolean running,
            LongAdder backlogCounter) {
        this.basketName = basketName;
        this.publicationService = publicationService;
        this.running = running;
        this.backlogCounter = backlogCounter;
        this.worker = Thread.ofVirtual()
                .name("basket-lane-" + basketName)
                .unstarted(this::runLoop);
        this.worker.start();
    }

    int queued() {
        return queue.size();
    }

    void offer(BasketPriceMessage message) {
        queue.offer(message);
        backlogCounter.increment();
    }

    void interruptWorker() {
        worker.interrupt();
    }

    private void runLoop() {
        while (running.get() || !queue.isEmpty()) {
            try {
                BasketPriceMessage message = queue.poll(LANE_POLL_TIMEOUT_MS, TimeUnit.MILLISECONDS);
                if (message == null) {
                    continue;
                }
                try {
                    publicationService.publishInOrder(message);
                } finally {
                    backlogCounter.decrement();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Lane error basket={}", basketName, e);
            }
        }
    }
}
