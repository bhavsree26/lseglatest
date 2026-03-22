package com.lseg.publisher.lseg;

import com.lseg.publisher.domain.BasketPriceMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Placeholder for embedding the official EMA SDK (OmmConsumer / OmmProvider).
 * Enable with {@code lseg.ema.mode=native-stub} to avoid HTTP calls during bring-up.
 */
@Component
@ConditionalOnProperty(name = "lseg.ema.mode", havingValue = "native-stub")
public class NativeEmaPublisherStub implements LsegEmaPublisher {

    private static final Logger log = LoggerFactory.getLogger(NativeEmaPublisherStub.class);

    private final boolean outboundPublishEnabled;

    public NativeEmaPublisherStub(
            @Value("${lseg.ema.outbound-publish-enabled:false}") boolean outboundPublishEnabled) {
        this.outboundPublishEnabled = outboundPublishEnabled;
    }

    @Override
    public void publish(BasketPriceMessage message) {
        if (!outboundPublishEnabled) {
            log.info(
                    "Native EMA stub (outbound disabled, no wire): {}",
                    message.toLogSummary());
            return;
        }
        log.info("Native EMA stub publish {}", message.toLogSummary());
    }
}
