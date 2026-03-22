package com.lseg.publisher.it;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.springframework.test.context.DynamicPropertyRegistry;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

/**
 * In-process EMA HTTP "proxy" for integration tests ({@code lseg.ema.mode=http-proxy}).
 */
final class EmaHttpWireMockSupport {

    private static final Object LOCK = new Object();
    private static volatile WireMockServer server;

    private EmaHttpWireMockSupport() {}

    static void registerEmaBaseUrl(DynamicPropertyRegistry registry) {
        synchronized (LOCK) {
            if (server == null || !server.isRunning()) {
                if (server != null) {
                    server = null;
                }
                WireMockServer wm = new WireMockServer(wireMockConfig().dynamicPort());
                wm.start();
                wm.stubFor(
                        post(urlPathEqualTo("/ema/v1/publish"))
                                .willReturn(aResponse().withStatus(200)));
                server = wm;
            }
            registry.add("lseg.ema.http.base-url", () -> "http://127.0.0.1:" + server.port());
        }
    }

    static WireMockServer server() {
        return server;
    }

    static void shutdown() {
        synchronized (LOCK) {
            if (server != null) {
                server.stop();
                server = null;
            }
        }
    }
}
