package com.lseg.publisher.service;

import com.lseg.publisher.config.PriceThresholdProperties;
import com.lseg.publisher.domain.BasketPriceMessage;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Relative change vs {@link PriceThresholdProperties#getMaxRelativeChangePercent()} on a configurable price basis.
 */
public final class PriceThresholdEvaluator {

    private PriceThresholdEvaluator() {}

    public static BigDecimal basisPrice(BasketPriceMessage m, PriceThresholdProperties.Basis basis) {
        return switch (basis) {
            case LAST -> m.lastPrice();
            case MID -> m.bidPrice().add(m.askPrice()).divide(BigDecimal.valueOf(2), MathContext.DECIMAL64);
        };
    }

    /**
     * @return percent change in range [0,∞), or empty if previous basis is zero (check skipped)
     */
    public static Optional<BigDecimal> relativeChangePercent(BigDecimal previousBasis, BigDecimal currentBasis) {
        if (previousBasis.compareTo(BigDecimal.ZERO) == 0) {
            return Optional.empty();
        }
        BigDecimal prev = previousBasis.abs();
        BigDecimal change =
                currentBasis.subtract(previousBasis).abs().divide(prev, 8, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
        return Optional.of(change);
    }

    /**
     * Breach when computed change is strictly greater than {@code maxPercent}.
     */
    public static boolean isBreach(BigDecimal changePercent, BigDecimal maxPercent) {
        return changePercent.compareTo(maxPercent) > 0;
    }
}
