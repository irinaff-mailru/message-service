package com.messaging.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * Кэширование ответов GET (LocalResponseCache): два одинаковых GET-запроса дают одно
 * обращение к бэкенду — второй ответ отдаётся из кэша.
 */
class GatewayCacheIT extends AbstractGatewayIT {

    @Test
    void repeatedGetIsServedFromCache() {
        String token = validToken("cache-user");
        String path = "/api/chat/cache-probe";

        for (int i = 0; i < 2; i++) {
            webTestClient.get().uri(path)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange()
                    .expectStatus().isOk()
                    .expectHeader().valueEquals("X-Backend", "A");
        }

        // Бэкенд получил запрос лишь однажды — второй ответ из кэша Gateway.
        assertThat(hits(path)).isEqualTo(1);
    }
}
