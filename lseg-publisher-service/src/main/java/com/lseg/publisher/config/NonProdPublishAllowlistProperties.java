package com.lseg.publisher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Restricts LSEG (EMA) outbound publishes to named baskets when not running the {@code prod} profile.
 * Solace ingest is unchanged; only the EMA publish step is gated.
 */
@ConfigurationProperties(prefix = "lseg.ema.non-prod-publish")
public class NonProdPublishAllowlistProperties {

    /**
     * When true and active Spring profiles do not include {@code prod}, only baskets in the allowlist are published to LSEG.
     */
    private boolean restrictToAllowlist = false;

    /**
     * Allowlist basket names (exact match to {@link com.lseg.publisher.domain.BasketPriceMessage#basketName()}).
     */
    private List<String> allowedBaskets = new ArrayList<>();

    /**
     * Optional comma-separated list (e.g. {@code BASKET_A,BASKET_B}) for env-friendly configuration; merged with {@link #allowedBaskets}.
     */
    private String allowedBasketsCsv = "";

    /**
     * When non-blank and {@link #restrictToAllowlist} is true (non-prod only), only baskets whose name ends with this
     * suffix (trimmed, case-sensitive) may publish to LSEG; the CSV/list allowlist is ignored in that case.
     */
    private String allowedBasketNameSuffix = "";

    public boolean isRestrictToAllowlist() {
        return restrictToAllowlist;
    }

    public void setRestrictToAllowlist(boolean restrictToAllowlist) {
        this.restrictToAllowlist = restrictToAllowlist;
    }

    public List<String> getAllowedBaskets() {
        return allowedBaskets;
    }

    public void setAllowedBaskets(List<String> allowedBaskets) {
        this.allowedBaskets = allowedBaskets != null ? allowedBaskets : new ArrayList<>();
    }

    public String getAllowedBasketsCsv() {
        return allowedBasketsCsv;
    }

    public void setAllowedBasketsCsv(String allowedBasketsCsv) {
        this.allowedBasketsCsv = allowedBasketsCsv != null ? allowedBasketsCsv : "";
    }

    public String getAllowedBasketNameSuffix() {
        return allowedBasketNameSuffix;
    }

    public void setAllowedBasketNameSuffix(String allowedBasketNameSuffix) {
        this.allowedBasketNameSuffix = allowedBasketNameSuffix != null ? allowedBasketNameSuffix : "";
    }

    /**
     * Resolved allowlist: YAML list plus CSV tokens, trimmed, no empty entries, insertion order preserved.
     */
    public Set<String> resolvedAllowedBaskets() {
        Set<String> s = new LinkedHashSet<>();
        for (String b : allowedBaskets) {
            if (b != null && !b.isBlank()) {
                s.add(b.trim());
            }
        }
        if (allowedBasketsCsv != null && !allowedBasketsCsv.isBlank()) {
            for (String p : allowedBasketsCsv.split(",")) {
                String t = p.trim();
                if (!t.isEmpty()) {
                    s.add(t);
                }
            }
        }
        return s;
    }
}
