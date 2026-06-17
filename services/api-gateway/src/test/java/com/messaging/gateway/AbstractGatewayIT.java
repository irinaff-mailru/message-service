package com.messaging.gateway;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.messaging.common.security.JwtProperties;
import com.messaging.common.security.JwtService;
import com.sun.net.httpserver.HttpServer;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Общая инфраструктура для интеграционных тестов Gateway: Redis (rate limiting), два
 * JDK-стаба-бэкенда (A — user/chat/message, B — groups-channels) со счётчиком обращений,
 * и выпуск валидных JWT тем же секретом, что в {@code application.yml}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class AbstractGatewayIT {

    private static final String JWT_SECRET = "local-dev-secret-local-dev-secret-32bytes";

    @SuppressWarnings("resource")
    protected static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379);

    protected static final HttpServer BACKEND_A;
    protected static final HttpServer BACKEND_B;

    /** Счётчик обращений к стабу по пути — для проверки кэширования. */
    protected static final ConcurrentHashMap<String, AtomicInteger> HITS = new ConcurrentHashMap<>();

    private static final JwtService JWT =
            new JwtService(new JwtProperties(JWT_SECRET, Duration.ofHours(1)));

    static {
        REDIS.start();
        BACKEND_A = startStub("A");
        BACKEND_B = startStub("B");
    }

    @Autowired
    protected WebTestClient webTestClient;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));

        String a = "http://localhost:" + BACKEND_A.getAddress().getPort();
        String b = "http://localhost:" + BACKEND_B.getAddress().getPort();
        registry.add("USER_SERVICE_URL", () -> a);
        registry.add("CHAT_HISTORY_URL", () -> a);
        registry.add("MESSAGE_SERVICE_URL", () -> a);
        registry.add("WEB_APP_URL", () -> a);
        registry.add("GROUPS_CHANNELS_URL", () -> b);

        // Низкий лимит, чтобы rate-limit-тест надёжно срабатывал; функциональные тесты шлют мало запросов.
        registry.add("RATE_LIMIT_RPS", () -> "5");
        registry.add("RATE_LIMIT_BURST", () -> "5");
    }

    protected String validToken(String userId) {
        return JWT.issueToken(userId);
    }

    protected int hits(String path) {
        AtomicInteger counter = HITS.get(path);
        return counter == null ? 0 : counter.get();
    }

    private static HttpServer startStub(String backendId) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                HITS.computeIfAbsent(path, p -> new AtomicInteger()).incrementAndGet();
                byte[] body = path.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("X-Backend", backendId);
                String forwardedUser = exchange.getRequestHeaders().getFirst("X-User-Id");
                if (forwardedUser != null) {
                    exchange.getResponseHeaders().add("X-Forwarded-User", forwardedUser);
                }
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
