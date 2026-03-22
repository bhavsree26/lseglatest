package com.lseg.publisher.messaging;

import com.lseg.publisher.domain.BasketPriceMessage;
import com.lseg.publisher.service.PriceCacheService;
import com.lseg.publisher.service.PricePublicationService;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.LongAdder;

/**
 * One FIFO queue + one long-lived virtual thread per basket so LSEG publishes stay ordered
 * per instrument while still scaling across baskets.
 */
@Component
public class BasketSequenceDispatcher {

    private final PricePublicationService publicationService;
    private final PriceCacheService priceCacheService;
    private final MeterRegistry meterRegistry;
    private final ConcurrentHashMap<String, BasketLane> lanes = new ConcurrentHashMap<>();
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final LongAdder totalBacklog = new LongAdder();

    public BasketSequenceDispatcher(
            PricePublicationService publicationService,
            PriceCacheService priceCacheService,
            MeterRegistry meterRegistry) {
        this.publicationService = publicationService;
        this.priceCacheService = priceCacheService;
        this.meterRegistry = meterRegistry;
    }

    @PostConstruct
    void registerMetrics() {
        Gauge.builder("basket.lanes.active", lanes, ConcurrentHashMap::size).register(meterRegistry);
        Gauge.builder("basket.queue.backlog.total", totalBacklog, LongAdder::sum).register(meterRegistry);
    }

    public void enqueue(BasketPriceMessage message) {
        priceCacheService.put(message);
        lanes.computeIfAbsent(
                        message.basketName(),
                        name -> new BasketLane(name, publicationService, running, totalBacklog))
                .offer(message);
    }

    @PreDestroy
    public void shutdown() {
        running.set(false);
        lanes.values().forEach(BasketLane::interruptWorker);
    }
}
