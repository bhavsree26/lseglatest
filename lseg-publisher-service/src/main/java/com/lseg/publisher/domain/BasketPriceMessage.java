package com.lseg.publisher.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BasketPriceMessage(
        @NotBlank String basketName,
        @NotNull BigDecimal bidPrice,
        @NotNull BigDecimal askPrice,
        @NotNull BigDecimal lastPrice,
        @NotBlank String currency,
        @NotNull Instant publishTime
) {
    /** Compact line for structured logs (avoids repeating field names at every call site). */
    public String toLogSummary() {
        return String.format(
                "basket=%s bid=%s ask=%s last=%s ccy=%s time=%s",
                basketName,
                bidPrice.stripTrailingZeros().toPlainString(),
                askPrice.stripTrailingZeros().toPlainString(),
                lastPrice.stripTrailingZeros().toPlainString(),
                currency,
                publishTime);
    }
}
