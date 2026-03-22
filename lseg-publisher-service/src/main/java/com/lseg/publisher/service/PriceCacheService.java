package com.lseg.publisher.service;

import com.lseg.publisher.domain.BasketPriceMessage;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PriceCacheService {

    private final ConcurrentHashMap<String, BasketPriceMessage> latest = new ConcurrentHashMap<>();

    public void put(BasketPriceMessage message) {
        latest.put(message.basketName(), message);
    }

    public BasketPriceMessage get(String basketName) {
        return latest.get(basketName);
    }

    public Collection<BasketPriceMessage> all() {
        return latest.values();
    }
}
