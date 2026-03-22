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

import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.awaitility.Awaitility.await;

/**
 * Pumps five basket JSON messages to Solace using the same semantics as the app ingress: {@code solace.jms.queue}
 * as a <strong>topic</strong> when {@code solace.jms.basket-consumer-pub-sub=true} (default for this profile).
 * The running Spring context consumes them, then {@code lseg.ema.mode=http-proxy} POSTs to the EMA adapter.
 * <p>
 * WireMock stubs {@code POST /ema/v1/publish}; the test asserts five calls. Use a real EMA base URL only if you
 * intentionally skip WireMock (not the default).
 * <p>
 * Requires a reachable broker and a topic (or queue if {@code SOLACE_JMS_BASKET_PUB_SUB=false}) your client may
 * publish to and the app may subscribe/consume. Local Docker: {@code docker compose up -d solace} and create the
 * matching topic subscription per Solace docs.
 * <p>
 * Run: {@code set RUN_SOLACE_IT=true} (Windows) or {@code export RUN_SOLACE_IT=true}, then {@code mvn verify}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("solace-topic-ema-it")
@EnabledIfEnvironmentVariable(named = "RUN_SOLACE_IT", matches = "true")
class SolaceBasketTopicToEmaIT {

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
    void publishToSolaceTopic_appConsumes_andEmaHttpIsCalled() throws Exception {
        Instant t = Instant.parse("2025-06-01T12:00:00Z");
        for (int i = 1; i <= 5; i++) {
            BasketPriceMessage msg = new BasketPriceMessage(
                    "SOLACE-TOPIC-EMA-BASKET-" + i,
                    BigDecimal.valueOf(100 + i),
                    BigDecimal.valueOf(101 + i),
                    BigDecimal.valueOf(100.5 + i),
                    "USD",
                    t);
            String json = objectMapper.writeValueAsString(msg);
            jmsTemplate.send(destinationName, session -> session.createTextMessage(json));
        }

        await().atMost(Duration.ofSeconds(90))
                .pollInterval(Duration.ofMillis(300))
                .untilAsserted(
                        () -> EmaHttpWireMockSupport.server()
                                .verify(5, postRequestedFor(urlPathEqualTo("/ema/v1/publish"))));
    }
}
