package com.lseg.publisher.lseg;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.lseg.publisher.domain.BasketPriceMessage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

class HttpEmaProxyPublisherWireMockTest {

    private static WireMockServer wireMockServer;

    @BeforeAll
    static void start() {
        wireMockServer = new WireMockServer(0);
        wireMockServer.start();
        wireMockServer.stubFor(
                post(urlPathEqualTo("/ema/v1/publish"))
                        .willReturn(aResponse().withStatus(200)));
    }

    @AfterAll
    static void stop() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    @AfterEach
    void resetRequestJournal() {
        wireMockServer.resetRequests();
    }

    @Test
    void postsJsonPayload() throws Exception {
        String base = "http://localhost:" + wireMockServer.port();
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        var publisher =
                new HttpEmaProxyPublisher(RestClient.builder().requestFactory(factory), objectMapper, base, true);
        var msg = new BasketPriceMessage(
                "WM-B1",
                BigDecimal.ONE,
                BigDecimal.TEN,
                BigDecimal.valueOf(5),
                "GBP",
                Instant.parse("2025-03-21T10:00:00Z"));
        publisher.publish(msg);

        wireMockServer.verify(postRequestedFor(urlPathEqualTo("/ema/v1/publish")));
    }

    @Test
    void skipsHttpWhenOutboundDisabled() throws Exception {
        String base = "http://localhost:" + wireMockServer.port();
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        var publisher =
                new HttpEmaProxyPublisher(RestClient.builder().requestFactory(factory), objectMapper, base, false);
        var msg = new BasketPriceMessage(
                "WM-B2",
                BigDecimal.ONE,
                BigDecimal.TEN,
                BigDecimal.valueOf(5),
                "GBP",
                Instant.parse("2025-03-21T10:00:00Z"));
        publisher.publish(msg);

        wireMockServer.verify(0, postRequestedFor(urlPathEqualTo("/ema/v1/publish")));
    }
}
