package com.lseg.publisher.it;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lseg.publisher.domain.BasketPriceMessage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.awaitility.Awaitility.await;

/**
 * Local end-to-end flow without a real EMA stack: Docker Solace (JMS) + in-process WireMock (EMA HTTP proxy).
 * <p>
 * The publisher runs with {@code lseg.ema.mode=http-proxy}; this test starts WireMock on a random port and overrides
 * {@code lseg.ema.http.base-url}. Basket JSON is published to the same destination as production semantics
 * ({@code solace.jms.queue} as a topic when {@code solace.jms.basket-consumer-pub-sub=true}).
 * <p>
 * <strong>Prerequisites</strong> (no cloud Solace or Refinitiv required):
 * <pre>
 *   docker compose up -d solace
 * </pre>
 * Default JMS: {@code tcp://127.0.0.1:55555}, user/password {@code default}/{@code default}, topic {@code basket/prices/v1}.
 * Override with {@code SOLACE_JMS_HOST}, {@code SOLACE_JMS_*}, {@code SOLACE_JMS_QUEUE} if needed (same as {@link SolaceBasketTopicToEmaIT}).
 * <p>
 * <strong>Run</strong> (Windows then verify):
 * <pre>
 *   set RUN_SOLACE_IT=true
 *   set SOLACE_IT_CONTINUOUS_SECONDS=10
 *   set SOLACE_IT_CONTINUOUS_INTERVAL_MS=200
 *   mvnw.cmd verify
 * </pre>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("solace-topic-ema-it")
@EnabledIfEnvironmentVariable(named = "RUN_SOLACE_IT", matches = "true")
class SolaceContinuousBasketPumpToEmaProxyIT {

    @DynamicPropertySource
    static void emaBaseUrl(DynamicPropertyRegistry registry) {
        EmaHttpWireMockSupport.registerEmaBaseUrl(registry);
    }

    @AfterAll
    static void stopWireMock() {
        EmaHttpWireMockSupport.shutdown();
    }

    @Autowired
    private JmsTemplate jmsTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${solace.jms.queue}")
    private String destinationName;

    @Test
    void continuousPump_appConsumes_andEmaProxyReceivesSameCount() throws Exception {
        int seconds = parsePositiveInt(System.getenv("SOLACE_IT_CONTINUOUS_SECONDS"), 8);
        int intervalMs = parsePositiveInt(System.getenv("SOLACE_IT_CONTINUOUS_INTERVAL_MS"), 250);

        Instant t0 = Instant.parse("2025-06-01T12:00:00Z");
        AtomicInteger sent = new AtomicInteger();
        Instant deadline = Instant.now().plusSeconds(seconds);
        int seq = 0;
        while (Instant.now().isBefore(deadline)) {
            seq++;
            BasketPriceMessage msg = new BasketPriceMessage(
                    "CONT-PUMP-BASKET-" + (seq % 4 + 1),
                    BigDecimal.valueOf(100 + (seq % 10)),
                    BigDecimal.valueOf(101 + (seq % 10)),
                    BigDecimal.valueOf(100.5 + (seq % 10)),
                    "USD",
                    t0.plusSeconds(seq));
            String json = objectMapper.writeValueAsString(msg);
            jmsTemplate.send(destinationName, session -> session.createTextMessage(json));
            sent.incrementAndGet();
            Thread.sleep(intervalMs);
        }

        int n = sent.get();
        await().atMost(Duration.ofSeconds(120))
                .pollInterval(Duration.ofMillis(400))
                .untilAsserted(
                        () -> EmaHttpWireMockSupport.server()
                                .verify(n, postRequestedFor(urlPathEqualTo("/ema/v1/publish"))));
    }

    private static int parsePositiveInt(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            int v = Integer.parseInt(raw.trim());
            return v > 0 ? v : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
