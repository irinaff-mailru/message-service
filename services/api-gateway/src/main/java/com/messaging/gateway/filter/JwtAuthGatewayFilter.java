package com.messaging.gateway.filter;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.messaging.common.security.JwtService;

import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Сквозная JWT-валидация на входе в Gateway: публичные маршруты пропускаются, остальные
 * требуют валидный Bearer-токен. Subject (userId) прокидывается вниз в заголовке
 * {@code X-User-Id}. Бизнес-логики не содержит — только аутентификация.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthGatewayFilter implements GlobalFilter, Ordered {

    public static final String USER_ID_HEADER = "X-User-Id";

    /**
     * Маршруты без аутентификации: регистрация/логин, WS-handshake (валидируется в Message
     * Service), actuator и статика фронтенда (страница логина грузится до выпуска токена).
     */
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/users/signup",
            "/api/users/login",
            "/ws",
            "/actuator",
            "/index.html",
            "/login.html",
            "/home.html",
            "/app.js",
            "/config.js",
            "/favicon.ico");

    private final JwtService jwtService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (isPublic(path)) {
            return chain.filter(exchange);
        }

        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return unauthorized(exchange, "Missing or malformed Authorization header");
        }

        String token = authorization.substring("Bearer ".length());
        try {
            String userId = jwtService.parseSubject(token);
            ServerHttpRequest mutated = request.mutate()
                    .header(USER_ID_HEADER, userId)
                    .build();
            return chain.filter(exchange.mutate().request(mutated).build());
        } catch (JwtException ex) {
            return unauthorized(exchange, "Invalid token");
        }
    }

    private boolean isPublic(String path) {
        // Корень отдаёт страницу логина — публичен. Точное сравнение: префиксное "/"
        // сделало бы публичными ВСЕ пути.
        if ("/".equals(path)) {
            return true;
        }
        return PUBLIC_PATHS.stream().anyMatch(path::startsWith);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"status\":401,\"code\":\"UNAUTHORIZED\",\"message\":\"" + message + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    /** До маршрутизации, но после стандартных фильтров адаптации запроса. */
    @Override
    public int getOrder() {
        return -1;
    }
}
