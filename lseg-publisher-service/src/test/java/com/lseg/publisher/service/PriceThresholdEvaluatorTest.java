package com.lseg.publisher.service;

import com.lseg.publisher.config.PriceThresholdProperties;
import com.lseg.publisher.domain.BasketPriceMessage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PriceThresholdEvaluatorTest {

    @Test
    void midBasis() {
        var m = new BasketPriceMessage("B", bd("99"), bd("101"), bd("100"), "USD", Instant.EPOCH);
        assertThat(PriceThresholdEvaluator.basisPrice(m, PriceThresholdProperties.Basis.MID)).isEqualByComparingTo(bd("100"));
    }

    @Test
    void relativeChangePercent_skipsWhenPreviousZero() {
        assertThat(PriceThresholdEvaluator.relativeChangePercent(BigDecimal.ZERO, bd("10"))).isEmpty();
    }

    @Test
    void relativeChangePercent_hundredPercentWhenDoubled() {
        assertThat(PriceThresholdEvaluator.relativeChangePercent(bd("100"), bd("200")).orElseThrow())
                .isEqualByComparingTo(bd("100"));
    }

    @Test
    void breachStrictlyGreaterThanMax() {
        assertThat(PriceThresholdEvaluator.isBreach(bd("1.01"), bd("1.0"))).isTrue();
        assertThat(PriceThresholdEvaluator.isBreach(bd("1.0"), bd("1.0"))).isFalse();
        assertThat(PriceThresholdEvaluator.isBreach(bd("0.5"), bd("1.0"))).isFalse();
    }

    private static BigDecimal bd(String s) {
        return new BigDecimal(s);
    }
}
