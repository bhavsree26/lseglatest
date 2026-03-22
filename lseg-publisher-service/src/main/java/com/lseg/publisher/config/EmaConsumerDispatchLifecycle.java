package com.lseg.publisher.config;

import com.refinitiv.ema.access.OmmConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * EMA consumer I/O requires periodic {@link OmmConsumer#dispatch(long)} on a worker thread.
 */
@Component
@ConditionalOnProperty(name = "lseg.ema.consumer.enabled", havingValue = "true")
public class EmaConsumerDispatchLifecycle implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(EmaConsumerDispatchLifecycle.class);

    private final OmmConsumer consumer;
    private volatile boolean running;
    private Thread dispatchThread;

    public EmaConsumerDispatchLifecycle(OmmConsumer consumer) {
        this.consumer = consumer;
    }

    @Override
    public void start() {
        running = true;
        dispatchThread = Thread.ofVirtual()
                .name("ema-consumer-dispatch")
                .start(this::dispatchLoop);
    }

    private void dispatchLoop() {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                consumer.dispatch(1000);
            } catch (Exception e) {
                log.warn("EMA consumer dispatch error", e);
            }
        }
    }

    @Override
    public void stop() {
        running = false;
        if (dispatchThread != null) {
            dispatchThread.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return 0;
    }
}
