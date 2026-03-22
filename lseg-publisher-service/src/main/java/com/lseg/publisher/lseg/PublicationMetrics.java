package com.lseg.publisher.lseg;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Micrometer recording for the publish path; histogram registration is optional to cut cardinality and allocation.
 */
@Component
public class PublicationMetrics {

    private final Counter publishSuccess;
    private final Counter publishFailure;
    private final Counter priceThresholdBreach;
    private final Counter nonProdAllowlistSkip;
    private final Timer publishLatency;
    private final MeterRegistry meterRegistry;

    public PublicationMetrics(
            MeterRegistry meterRegistry,
            @Value("${lseg.performance.metrics.publish-latency-histogram:false}") boolean latencyHistogram) {
        this.meterRegistry = meterRegistry;
        this.publishSuccess = meterRegistry.counter("lseg.publish.success");
        this.publishFailure = meterRegistry.counter("lseg.publish.failure");
        this.priceThresholdBreach = meterRegistry.counter("lseg.publish.price_threshold_breach");
        this.nonProdAllowlistSkip = meterRegistry.counter("lseg.publish.non_prod_allowlist_skip");
        Timer.Builder tb = Timer.builder("lseg.publish.latency");
        if (latencyHistogram) {
            tb.publishPercentileHistogram();
        }
        this.publishLatency = tb.register(meterRegistry);
    }

    public Timer.Sample startPublishTimer() {
        return Timer.start(meterRegistry);
    }

    public void recordPublishSuccess(Timer.Sample sample) {
        sample.stop(publishLatency);
        publishSuccess.increment();
    }

    public void recordPublishFailure(Timer.Sample sample) {
        sample.stop(publishLatency);
        publishFailure.increment();
    }

    public void recordPriceThresholdBreach() {
        priceThresholdBreach.increment();
    }

    public void recordNonProdAllowlistSkip() {
        nonProdAllowlistSkip.increment();
    }
}
