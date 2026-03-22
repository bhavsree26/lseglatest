package com.lseg.publisher.service;

import com.lseg.publisher.config.PriceThresholdProperties;
import com.lseg.publisher.domain.BasketPriceMessage;
import com.lseg.publisher.lseg.LsegEmaPublisher;
import com.lseg.publisher.lseg.PublicationMetrics;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PricePublicationService {

    private static final Logger log = LoggerFactory.getLogger(PricePublicationService.class);

    private final LsegEmaPublisher lsegEmaPublisher;
    private final WorkflowStatusService workflowStatusService;
    private final PublicationMetrics publicationMetrics;
    private final PriceThresholdProperties thresholdProperties;
    private final NonProdLsegPublishGate nonProdLsegPublishGate;
    private final ConcurrentHashMap<String, BasketPriceMessage> lastPublishedSuccessfully = new ConcurrentHashMap<>();

    public PricePublicationService(
            LsegEmaPublisher lsegEmaPublisher,
            WorkflowStatusService workflowStatusService,
            PublicationMetrics publicationMetrics,
            PriceThresholdProperties thresholdProperties,
            NonProdLsegPublishGate nonProdLsegPublishGate) {
        this.lsegEmaPublisher = lsegEmaPublisher;
        this.workflowStatusService = workflowStatusService;
        this.publicationMetrics = publicationMetrics;
        this.thresholdProperties = thresholdProperties;
        this.nonProdLsegPublishGate = nonProdLsegPublishGate;
    }

    /**
     * Invoked sequentially per basket from a dedicated virtual thread.
     */
    public void publishInOrder(BasketPriceMessage message) {
        if (thresholdProperties.isEnabled()) {
            BasketPriceMessage previous = lastPublishedSuccessfully.get(message.basketName());
            if (previous != null) {
                BigDecimal prevBasis = PriceThresholdEvaluator.basisPrice(previous, thresholdProperties.getBasis());
                BigDecimal curBasis = PriceThresholdEvaluator.basisPrice(message, thresholdProperties.getBasis());
                Optional<BigDecimal> changePercent = PriceThresholdEvaluator.relativeChangePercent(prevBasis, curBasis);
                if (changePercent.isPresent()
                        && PriceThresholdEvaluator.isBreach(
                                changePercent.get(), thresholdProperties.getMaxRelativeChangePercent())) {
                    publicationMetrics.recordPriceThresholdBreach();
                    String detail = thresholdDetail(prevBasis, curBasis, changePercent.get());
                    log.warn(
                            "Price threshold breach basket={} changePercent={}% maxPercent={}% mode={}",
                            message.basketName(),
                            changePercent.get().stripTrailingZeros().toPlainString(),
                            thresholdProperties.getMaxRelativeChangePercent().stripTrailingZeros().toPlainString(),
                            thresholdProperties.getOnBreach());
                    if (thresholdProperties.getOnBreach() == PriceThresholdProperties.OnBreach.BLOCK) {
                        workflowStatusService.markPriceThresholdBreached(message.basketName(), detail);
                        return;
                    }
                }
            }
        }

        if (!nonProdLsegPublishGate.isPublishPermitted(message.basketName())) {
            publicationMetrics.recordNonProdAllowlistSkip();
            workflowStatusService.markFailure(message.basketName(), nonProdLsegPublishGate.detailForSkip());
            return;
        }

        workflowStatusService.markPublishingStart(message.basketName());
        Timer.Sample sample = publicationMetrics.startPublishTimer();
        try {
            lsegEmaPublisher.publish(message);
            publicationMetrics.recordPublishSuccess(sample);
            workflowStatusService.markSuccess(message.basketName());
            lastPublishedSuccessfully.put(message.basketName(), message);
        } catch (Exception e) {
            publicationMetrics.recordPublishFailure(sample);
            log.warn("LSEG publish failed basket={}", message.basketName(), e);
            workflowStatusService.markFailure(message.basketName(), e.getMessage());
        }
    }

    private String thresholdDetail(BigDecimal previousBasis, BigDecimal currentBasis, BigDecimal changePercent) {
        BigDecimal max = thresholdProperties.getMaxRelativeChangePercent();
        return "Price change "
                + changePercent.setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                + "% exceeds threshold "
                + max.stripTrailingZeros().toPlainString()
                + "% (basis="
                + thresholdProperties.getBasis()
                + ", previous="
                + previousBasis.stripTrailingZeros().toPlainString()
                + ", current="
                + currentBasis.stripTrailingZeros().toPlainString()
                + ")";
    }
}
