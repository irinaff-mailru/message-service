package com.messaging.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * Безопасность Gateway: защищённые маршруты требуют валидный JWT, публичные (login)
 * проходят без токена; subject прокидывается вниз в {@code X-User-Id}.
 */
class GatewaySecurityIT extends AbstractGatewayIT {

    @Test
    void missingTokenIsRejected() {
        webTestClient.get().uri("/api/users/alice").exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void invalidTokenIsRejected() {
        webTestClient.get().uri("/api/users/alice")
                .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt").exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void validTokenIsProxiedAndForwardsUserId() {
        webTestClient.get().uri("/api/users/alice")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken("alice")).exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "A")
                .expectHeader().valueEquals("X-Forwarded-User", "alice");
    }

    @Test
    void publicLoginPathBypassesAuth() {
        webTestClient.post().uri("/api/users/login").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "A");
    }

    @Test
    void publicStaticPageBypassesAuth() {
        // Страница логина грузится до выпуска токена — должна отдаваться без авторизации.
        webTestClient.get().uri("/login.html").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "A");
    }

    @Test
    void rootPathIsPublic() {
        webTestClient.get().uri("/").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Backend", "A");
    }
}
