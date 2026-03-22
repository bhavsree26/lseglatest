package com.lseg.publisher.messaging;

import com.lseg.publisher.domain.BasketPriceMessage;
import com.lseg.publisher.proto.BasketPrice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class BasketPriceProtobufMapperTest {

    @Test
    void roundTrip_matchesDomainRecord() throws Exception {
        Instant t = Instant.parse("2025-06-01T12:00:00Z");
        BasketPrice pb = BasketPrice.newBuilder()
                .setBasketName("WM-B1")
                .setBidPrice("1.0")
                .setAskPrice("2.0")
                .setLastPrice("1.5")
                .setCurrency("USD")
                .setPublishTimeEpochMs(t.toEpochMilli())
                .build();
        BasketPriceMessage m = BasketPriceProtobufMapper.toDomain(pb.toByteArray());
        assertThat(m.basketName()).isEqualTo("WM-B1");
        assertThat(m.bidPrice()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(m.askPrice()).isEqualByComparingTo(BigDecimal.valueOf(2));
        assertThat(m.lastPrice()).isEqualByComparingTo(new BigDecimal("1.5"));
        assertThat(m.currency()).isEqualTo("USD");
        assertThat(m.publishTime()).isEqualTo(t);
    }
}
