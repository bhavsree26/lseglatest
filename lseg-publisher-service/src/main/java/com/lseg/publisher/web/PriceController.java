package com.lseg.publisher.web;

import com.lseg.publisher.domain.BasketPriceMessage;
import com.lseg.publisher.messaging.BasketSequenceDispatcher;
import com.lseg.publisher.service.PriceCacheService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/prices")
public class PriceController {

    private static final Logger log = LoggerFactory.getLogger(PriceController.class);

    private final PriceCacheService priceCacheService;
    private final BasketSequenceDispatcher basketSequenceDispatcher;

    public PriceController(PriceCacheService priceCacheService, BasketSequenceDispatcher basketSequenceDispatcher) {
        this.priceCacheService = priceCacheService;
        this.basketSequenceDispatcher = basketSequenceDispatcher;
    }

    @GetMapping
    public List<BasketPriceMessage> list() {
        return List.copyOf(priceCacheService.all());
    }

    @GetMapping("/{basketName}")
    public ResponseEntity<BasketPriceMessage> one(@PathVariable String basketName) {
        BasketPriceMessage p = priceCacheService.get(basketName);
        return p == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(p);
    }

    /**
     * Enqueues a manual publish on the same per-basket lane as Solace traffic (ordering preserved).
     */
    @PostMapping("/publish")
    public ResponseEntity<Void> publish(@Valid @RequestBody BasketPriceMessage message) {
        log.info("POST /api/v1/prices/publish accepted {}", message.toLogSummary());
        basketSequenceDispatcher.enqueue(message);
        return ResponseEntity.accepted().build();
    }
}
