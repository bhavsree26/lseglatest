package com.lseg.publisher.service;

import com.lseg.publisher.config.NonProdPublishAllowlistProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * When {@link NonProdPublishAllowlistProperties#isRestrictToAllowlist()} is true and the app is not in profile {@code prod},
 * LSEG publish is allowed only if the basket passes {@link NonProdPublishAllowlistProperties#getAllowedBasketNameSuffix()}
 * (when non-blank) or appears in the configured allowlist.
 */
@Component
public class NonProdLsegPublishGate {

    private static final Logger log = LoggerFactory.getLogger(NonProdLsegPublishGate.class);

    static final String DETAIL_NOT_ON_ALLOWLIST =
            "Non-prod allowlist: basket not permitted for LSEG publish";
    static final String DETAIL_ALLOWLIST_EMPTY =
            "Non-prod allowlist enabled but no baskets configured; LSEG publish blocked";
    static final String DETAIL_SUFFIX_MISMATCH =
            "Non-prod: basket name must end with configured suffix for LSEG publish";

    private final Environment environment;
    private final NonProdPublishAllowlistProperties properties;

    public NonProdLsegPublishGate(Environment environment, NonProdPublishAllowlistProperties properties) {
        this.environment = environment;
        this.properties = properties;
    }

    /**
     * @return true if this message may be sent to LSEG (EMA); false to skip outbound publish.
     */
    public boolean isPublishPermitted(String basketName) {
        if (environment.acceptsProfiles(Profiles.of("prod"))) {
            return true;
        }
        if (!properties.isRestrictToAllowlist()) {
            return true;
        }
        String suffix = properties.getAllowedBasketNameSuffix();
        if (suffix != null && !suffix.isBlank()) {
            String t = suffix.trim();
            boolean permitted = basketName != null && basketName.endsWith(t);
            if (!permitted) {
                log.info("Skipping LSEG publish (non-prod suffix filter) basket={} requiredSuffix={}", basketName, t);
            }
            return permitted;
        }
        Set<String> allowed = properties.resolvedAllowedBaskets();
        if (allowed.isEmpty()) {
            log.warn(
                    "lseg.ema.non-prod-publish.restrict-to-allowlist is true but allowed-baskets is empty; blocking all LSEG publishes");
            return false;
        }
        boolean permitted = allowed.contains(basketName);
        if (!permitted) {
            log.info("Skipping LSEG publish (non-prod allowlist) basket={}", basketName);
        }
        return permitted;
    }

    /** Detail string for {@link WorkflowStatusService#markFailure} when {@link #isPublishPermitted} is false. */
    public String detailForSkip() {
        if (properties.getAllowedBasketNameSuffix() != null && !properties.getAllowedBasketNameSuffix().isBlank()) {
            return DETAIL_SUFFIX_MISMATCH;
        }
        if (properties.resolvedAllowedBaskets().isEmpty()) {
            return DETAIL_ALLOWLIST_EMPTY;
        }
        return DETAIL_NOT_ON_ALLOWLIST;
    }
}
