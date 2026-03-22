package com.lseg.publisher.lseg;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lseg.publisher.domain.BasketPriceMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Local / integration-friendly publisher that POSTs to a WireMock or sidecar proxy
 * that mimics EMA endpoints. Swap for native EMA implementation in production.
 */
@Component
@ConditionalOnProperty(name = "lseg.ema.mode", havingValue = "http-proxy")
public class HttpEmaProxyPublisher implements LsegEmaPublisher {

    private static final Logger log = LoggerFactory.getLogger(HttpEmaProxyPublisher.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final boolean outboundPublishEnabled;

    public HttpEmaProxyPublisher(
            RestClient.Builder builder,
            ObjectMapper objectMapper,
            @Value("${lseg.ema.http.base-url:http://localhost:18089}") String baseUrl,
            @Value("${lseg.ema.outbound-publish-enabled:false}") boolean outboundPublishEnabled) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;
        this.outboundPublishEnabled = outboundPublishEnabled;
    }

    @Override
    public void publish(BasketPriceMessage message) throws Exception {
        if (!outboundPublishEnabled) {
            log.info(
                    "EMA http-proxy skipped (outbound disabled): {}",
                    message.toLogSummary());
            return;
        }
        byte[] body = objectMapper.writeValueAsBytes(message);
        restClient.post()
                .uri("/ema/v1/publish")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
        log.info("EMA http-proxy: POST /ema/v1/publish ok {}", message.toLogSummary());
    }
}
