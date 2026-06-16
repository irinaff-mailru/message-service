package com.messaging.gateway;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Маршрутизация Gateway: каждый внешний путь проксируется в нужный бэкенд. Два JDK-стаба
 * («A» — user/chat/message, «B» — groups-channels) подтверждают и проксирование, и порядок
 * маршрутов (более специфичный путь groups-channels уходит в B, а не в user-service).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRoutingIT {

    private static final HttpServer backendA = startStub("A");
    private static final HttpServer backendB = startStub("B");

    @Autowired
    private WebTestClient webTestClient;

    @DynamicPropertySource
    static void routes(DynamicPropertyRegistry registry) {
        String a = "http://localhost:" + backendA.getAddress().getPort();
        String b = "http://localhost:" + backendB.getAddress().getPort();
        registry.add("USER_SERVICE_URL", () -> a);
        registry.add("CHAT_HISTORY_URL", () -> a);
        registry.add("MESSAGE_SERVICE_URL", () -> a);
        registry.add("GROUPS_CHANNELS_URL", () -> b);
    }

    @AfterAll
    static void stopStubs() {
        backendA.stop(0);
        backendB.stop(0);
    }

    @Test
    void userPathRoutesToUserService() {
        webTestClient.get().uri("/api/users/alice").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "A");
    }

    @Test
    void chatPathRoutesToChatHistory() {
        webTestClient.get().uri("/api/chat/homepage?userId=bob").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "A");
    }

    @Test
    void groupsPathRoutesToGroupsChannels() {
        webTestClient.get().uri("/api/groups/g1/users").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "B");
    }

    @Test
    void userGroupsChannelsPathRoutesToGroupsChannelsNotUserService() {
        webTestClient.get().uri("/api/users/alice/groups-channels").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "B");
    }

    private static HttpServer startStub(String backendId) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                byte[] body = exchange.getRequestURI().getPath().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("X-Backend", backendId);
                exchange.sendResponseHeaders(200, body.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start stub backend " + backendId, e);
        }
    }
}
