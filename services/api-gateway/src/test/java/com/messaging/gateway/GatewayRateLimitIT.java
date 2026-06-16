package com.messaging.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * Rate limiting (Redis-backed): при burst=5 поток запросов сверх лимита получает 429.
 * POST используется намеренно — чтобы кэш ответов не подменял реальные обращения.
 */
class GatewayRateLimitIT extends AbstractGatewayIT {

    @Test
    void burstOverLimitYields429() {
        String token = validToken("rate-user");
        AtomicInteger tooMany = new AtomicInteger();

        IntStream.range(0, 30).forEach(i ->
                webTestClient.post().uri("/api/users/rate-user")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .exchange()
                        .expectBody().consumeWith(result -> {
                            if (result.getStatus().value() == 429) {
                                tooMany.incrementAndGet();
                            }
                        }));

        assertThat(tooMany.get()).isPositive();
    }
}
