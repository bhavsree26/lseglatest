package com.lseg.publisher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "lseg.price-threshold")
public class PriceThresholdProperties {

    /**
     * When true, compare incoming price to the last successfully published price for the basket.
     */
    private boolean enabled = false;

    /**
     * Maximum allowed relative change in percent (e.g. 1.0 for 1%). Breach when actual change is strictly greater.
     */
    private BigDecimal maxRelativeChangePercent = new BigDecimal("1.0");

    /**
     * BLOCK: skip LSEG publish and set workflow to PRICE_THRESHOLD_BREACHED.
     * WARN: log and increment metrics only; publish continues.
     */
    private OnBreach onBreach = OnBreach.BLOCK;

    /**
     * LAST: {@link com.lseg.publisher.domain.BasketPriceMessage#lastPrice()}.
     * MID: arithmetic mean of bid and ask.
     */
    private Basis basis = Basis.LAST;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public BigDecimal getMaxRelativeChangePercent() {
        return maxRelativeChangePercent;
    }

    public void setMaxRelativeChangePercent(BigDecimal maxRelativeChangePercent) {
        this.maxRelativeChangePercent = maxRelativeChangePercent;
    }

    public OnBreach getOnBreach() {
        return onBreach;
    }

    public void setOnBreach(OnBreach onBreach) {
        this.onBreach = onBreach;
    }

    public Basis getBasis() {
        return basis;
    }

    public void setBasis(Basis basis) {
        this.basis = basis;
    }

    public enum OnBreach {
        BLOCK,
        WARN
    }

    public enum Basis {
        LAST,
        MID
    }
}
