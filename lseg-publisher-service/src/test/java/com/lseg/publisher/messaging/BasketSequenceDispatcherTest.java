package com.lseg.publisher.messaging;

import com.lseg.publisher.domain.BasketPriceMessage;
import com.lseg.publisher.service.PriceCacheService;
import com.lseg.publisher.service.PricePublicationService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BasketSequenceDispatcherTest {

    @Mock
    private PricePublicationService publicationService;

    private BasketSequenceDispatcher dispatcher;

    @AfterEach
    void tearDown() {
        if (dispatcher != null) {
            dispatcher.shutdown();
        }
    }

    @Test
    void sameBasketProcessedInOrder() throws Exception {
        var cache = new PriceCacheService();
        dispatcher = new BasketSequenceDispatcher(publicationService, cache, new SimpleMeterRegistry());
        var b = "B-ORDER";
        var m1 = msg(b, 1);
        var m2 = msg(b, 2);
        var m3 = msg(b, 3);
        dispatcher.enqueue(m1);
        dispatcher.enqueue(m2);
        dispatcher.enqueue(m3);

        ArgumentCaptor<BasketPriceMessage> cap = ArgumentCaptor.forClass(BasketPriceMessage.class);
        verify(publicationService, timeout(5000).times(3)).publishInOrder(cap.capture());
        assertThat(cap.getAllValues()).containsExactly(m1, m2, m3);
    }

    @Test
    @Tag("regression")
    void distinctBasketsRunConcurrently() throws Exception {
        var cache = new PriceCacheService();
        dispatcher = new BasketSequenceDispatcher(publicationService, cache, new SimpleMeterRegistry());
        List<Thread> seen = new CopyOnWriteArrayList<>();
        org.mockito.Mockito.doAnswer(inv -> {
            seen.add(Thread.currentThread());
            return null;
        }).when(publicationService).publishInOrder(org.mockito.ArgumentMatchers.any());

        dispatcher.enqueue(msg("X", 1));
        dispatcher.enqueue(msg("Y", 1));
        verify(publicationService, timeout(5000).times(2)).publishInOrder(org.mockito.ArgumentMatchers.any());
        assertThat(seen).hasSize(2);
        assertThat(seen.get(0)).isNotSameAs(seen.get(1));
    }

    private static BasketPriceMessage msg(String basket, int seq) {
        return new BasketPriceMessage(
                basket,
                BigDecimal.valueOf(seq),
                BigDecimal.valueOf(seq + 1),
                BigDecimal.valueOf(seq + 0.5),
                "USD",
                Instant.parse("2025-01-01T00:00:00Z"));
    }
}
