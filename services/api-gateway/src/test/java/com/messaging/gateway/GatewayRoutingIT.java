package com.messaging.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * Маршрутизация Gateway: каждый внешний путь проксируется в нужный бэкенд. Подтверждает
 * и проксирование, и порядок маршрутов (более специфичный путь groups-channels уходит в B,
 * а не в user-service). Запросы идут с валидным JWT (фильтр аутентификации глобальный).
 */
class GatewayRoutingIT extends AbstractGatewayIT {

    @Test
    void userPathRoutesToUserService() {
        webTestClient.get().uri("/api/users/alice")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("alice")).exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "A");
    }

    @Test
    void chatPathRoutesToChatHistory() {
        webTestClient.get().uri("/api/chat/homepage?userId=bob")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("bob")).exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "A");
    }

    @Test
    void groupsPathRoutesToGroupsChannels() {
        webTestClient.get().uri("/api/groups/g1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("alice")).exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "B");
    }

    @Test
    void userGroupsChannelsPathRoutesToGroupsChannelsNotUserService() {
        webTestClient.get().uri("/api/users/alice/groups-channels")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("alice")).exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "B");
    }

    @Test
    void staticPathRoutesToWebApp() {
        // Статика фронтенда отдаётся через Gateway (единая точка входа, один origin).
        webTestClient.get().uri("/app.js").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "A");
    }
}
