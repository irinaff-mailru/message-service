package com.messaging.gateway.config;

import com.messaging.gateway.filter.JwtAuthGatewayFilter;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

/**
 * Rate limiting (Redis-backed RequestRateLimiter): защита от перегрузок и brute-force.
 * Ключ — аутентифицированный пользователь ({@code X-User-Id}), иначе IP клиента
 * (публичные маршруты, например login).
 */
@Configuration
public class RateLimitConfig {

    @Bean
    public KeyResolver rateLimitKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders().getFirst(JwtAuthGatewayFilter.USER_ID_HEADER);
            if (userId != null && !userId.isBlank()) {
                return Mono.just(userId);
            }
            var remote = exchange.getRequest().getRemoteAddress();
            String ip = remote != null ? remote.getAddress().getHostAddress() : "unknown";
            return Mono.just(ip);
        };
    }
}
