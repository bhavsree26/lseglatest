package com.lseg.publisher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Solace basket ingress payload: JSON (default), Protocol Buffers, or per-message header {@value #JMS_PROPERTY_FORMAT}.
 */
@ConfigurationProperties(prefix = "lseg.messaging")
public class BasketPayloadProperties {

    /**
     * JMS string property interpreted when {@link BasketPayloadFormat#AUTO}.
     * Producers set {@code protobuf} or {@code json}.
     */
    public static final String JMS_PROPERTY_FORMAT = "LsegPayloadFormat";

    public enum BasketPayloadFormat {
        /** UTF-8 JSON in {@link jakarta.jms.TextMessage} or {@link jakarta.jms.BytesMessage}. */
        json,
        /** Binary {@link com.google.protobuf.GeneratedMessageV3} in {@link jakarta.jms.BytesMessage} only. */
        protobuf,
        /**
         * Use {@value #JMS_PROPERTY_FORMAT} on the JMS message; if absent, fall back to {@link #autoFallback}.
         */
        auto
    }

    private BasketPayloadFormat basketPayloadFormat = BasketPayloadFormat.json;

    /** When {@code auto} and the JMS property is missing. */
    private BasketPayloadFormat autoFallback = BasketPayloadFormat.json;

    public BasketPayloadFormat getBasketPayloadFormat() {
        return basketPayloadFormat;
    }

    public void setBasketPayloadFormat(BasketPayloadFormat basketPayloadFormat) {
        this.basketPayloadFormat = basketPayloadFormat;
    }

    public BasketPayloadFormat getAutoFallback() {
        return autoFallback;
    }

    public void setAutoFallback(BasketPayloadFormat autoFallback) {
        this.autoFallback = autoFallback;
    }
}
