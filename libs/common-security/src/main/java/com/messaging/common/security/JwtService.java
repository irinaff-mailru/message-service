package com.messaging.common.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Выпуск и валидация JWT (HS256). Subject токена — {@code userId}.
 */
public class JwtService {

    private final SecretKey key;
    private final java.time.Duration ttl;

    public JwtService(JwtProperties properties) {
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.ttl = properties.ttl();
    }

    /** Выпускает подписанный токен с subject = userId и сроком жизни {@code ttl}. */
    public String issueToken(String userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }

    /**
     * Проверяет подпись и срок действия токена и возвращает subject (userId).
     *
     * @throws JwtException если токен невалиден (битая подпись, протух, неверный формат)
     */
    public String parseSubject(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }
}
