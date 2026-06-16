package com.messaging.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;

import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-32b";
    private static final String OTHER_SECRET = "another-secret-another-secret-32bytes!!";

    private JwtService service(String secret, Duration ttl) {
        return new JwtService(new JwtProperties(secret, ttl));
    }

    @Test
    void issuesAndValidatesToken() {
        JwtService service = service(SECRET, Duration.ofMinutes(15));

        String token = service.issueToken("user-42");

        assertThat(service.parseSubject(token)).isEqualTo("user-42");
    }

    @Test
    void rejectsExpiredToken() {
        JwtService service = service(SECRET, Duration.ofSeconds(-1));

        String token = service.issueToken("user-42");

        assertThatThrownBy(() -> service.parseSubject(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void rejectsTokenWithTamperedSignature() {
        String token = service(SECRET, Duration.ofMinutes(15)).issueToken("user-42");
        JwtService verifierWithOtherKey = service(OTHER_SECRET, Duration.ofMinutes(15));

        assertThatThrownBy(() -> verifierWithOtherKey.parseSubject(token))
                .isInstanceOf(SignatureException.class);
    }
}
