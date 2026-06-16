package com.messaging.common.security;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Конфигурация JWT, выносится в {@code application.yml} и переопределяется env-переменными
 * ({@code SECURITY_JWT_SECRET}, {@code SECURITY_JWT_TTL}).
 *
 * <pre>
 * security:
 *   jwt:
 *     secret: ${JWT_SECRET:...минимум 32 байта для HS256...}
 *     ttl: PT15M
 * </pre>
 *
 * @param secret HMAC-секрет (минимум 32 байта для HS256)
 * @param ttl    время жизни токена
 */
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(String secret, Duration ttl) {
}
