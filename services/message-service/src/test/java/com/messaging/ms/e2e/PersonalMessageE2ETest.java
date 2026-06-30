package com.messaging.ms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.messaging.common.security.JwtProperties;
import com.messaging.common.security.JwtService;
import com.messaging.connection.ConnectionManagerApplication;
import com.messaging.chat.ChatHistoryServiceApplication;
import com.messaging.ms.MessageServiceApplication;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.web.client.RestClient;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Сквозная доставка личного сообщения между ДВУМЯ инстансами Message Service.
 * Поднимаются реальные инфраструктура (Kafka, Redis, Mongo), Connection Manager,
 * Chat History и два инстанса MS. JWT выпускаются напрямую общим секретом
 * (логин/регистрация покрыты тестами User Service отдельно).
 */
@Testcontainers
class PersonalMessageE2ETest {

    private static final String SECRET = "e2e-secret-e2e-secret-e2e-secret-32bytes";

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7"))
            .withExposedPorts(6379);
    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");
    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.1");

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final JwtService JWT = new JwtService(new JwtProperties(SECRET, Duration.ofHours(1)));

    private static ConfigurableApplicationContext connectionManager;
    private static ConfigurableApplicationContext chatHistory;
    private static ConfigurableApplicationContext ms1;
    private static ConfigurableApplicationContext ms2;

    private static int cmPort;
    private static int chPort;
    private static int ms1Port;
    private static int ms2Port;

    @BeforeAll
    static void startServices() {
        connectionManager = run(ConnectionManagerApplication.class, Map.of(
                "server.port", "0",
                "spring.data.redis.host", redis.getHost(),
                "spring.data.redis.port", redis.getMappedPort(6379),
                "connection.registry.ttl", "PT5M"));
        cmPort = port(connectionManager);

        chatHistory = run(ChatHistoryServiceApplication.class, Map.of(
                "server.port", "0",
                "spring.data.mongodb.uri", mongo.getReplicaSetUrl()));
        chPort = port(chatHistory);

        ms1 = startMessageService("ms-1");
        ms1Port = port(ms1);
        ms2 = startMessageService("ms-2");
        ms2Port = port(ms2);
    }

    /**
     * groups-channels-service (testImplementation) тянет JPA+Liquibase на общий тест-classpath
     * этой JVM; ни одно приложение здесь не использует реляционную БД — гасим её autoconfig,
     * иначе DataSource требует JDBC URL и контекст не поднимается.
     */
    private static final String DB_AUTOCONFIG_EXCLUDE = String.join(",",
            "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration",
            "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration",
            "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration",
            "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration",
            "org.springframework.boot.autoconfigure.liquibase.LiquibaseAutoConfiguration");

    /** Передаём переопределения как командные аргументы (высший приоритет над application.yml). */
    private static ConfigurableApplicationContext run(Class<?> app, Map<String, Object> properties) {
        Map<String, Object> merged = new LinkedHashMap<>(properties);
        merged.putIfAbsent("spring.autoconfigure.exclude", DB_AUTOCONFIG_EXCLUDE);
        String[] args = merged.entrySet().stream()
                .map(entry -> "--" + entry.getKey() + "=" + entry.getValue())
                .toArray(String[]::new);
        return new SpringApplicationBuilder(app).bannerMode(org.springframework.boot.Banner.Mode.OFF).run(args);
    }

    @AfterAll
    static void stopServices() {
        for (ConfigurableApplicationContext ctx : new ConfigurableApplicationContext[]{ms2, ms1, chatHistory, connectionManager}) {
            if (ctx != null) {
                ctx.close();
            }
        }
    }

    private static ConfigurableApplicationContext startMessageService(String instanceId) {
        return run(MessageServiceApplication.class, Map.of(
                "server.port", "0",
                "message.instance-id", instanceId,
                "spring.kafka.bootstrap-servers", kafka.getBootstrapServers(),
                "connection-manager.base-url", "http://localhost:" + cmPort,
                "chat-history.base-url", "http://localhost:" + chPort,
                "security.jwt.secret", SECRET,
                "security.jwt.ttl", "PT1H"));
    }

    @Test
    void deliversMessageBetweenTwoInstancesOnline() throws Exception {
        String userA = UUID.randomUUID().toString();
        String userB = UUID.randomUUID().toString();

        CollectingHandler handlerB = new CollectingHandler();
        WebSocketSession sessionA = connect(ms1Port, userA, new CollectingHandler());
        WebSocketSession sessionB = connect(ms2Port, userB, handlerB);

        waitUntil(() -> isOnline(userA) && isOnline(userB), Duration.ofSeconds(10));

        long start = System.currentTimeMillis();
        sessionA.sendMessage(new TextMessage(json(userB, "hello-cross-instance")));

        String received = handlerB.queue.poll(15, TimeUnit.SECONDS);
        long latency = System.currentTimeMillis() - start;

        assertThat(received).isNotNull();
        assertThat(MAPPER.readTree(received).get("text").asText()).isEqualTo("hello-cross-instance");
        assertThat(latency).isLessThan(5_000);

        sessionA.close();
        sessionB.close();
    }

    @Test
    void offlineRecipientGetsMissedMessageViaHomepage() throws Exception {
        String userA = UUID.randomUUID().toString();
        String userB = UUID.randomUUID().toString();

        WebSocketSession sessionA = connect(ms1Port, userA, new CollectingHandler());
        WebSocketSession sessionB = connect(ms2Port, userB, new CollectingHandler());
        waitUntil(() -> isOnline(userB), Duration.ofSeconds(10));

        // B уходит в offline
        sessionB.close();
        waitUntil(() -> !isOnline(userB), Duration.ofSeconds(10));

        sessionA.sendMessage(new TextMessage(json(userB, "while-you-were-away")));

        // B возвращается и забирает пропущенные через Chat History.
        // getHomepage помечает сообщения доставленными, поэтому опрашиваем и фиксируем
        // результат в один проход (без повторного, уже опустошающего, запроса).
        boolean missedDelivered = false;
        long deadline = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < deadline) {
            if (homepageContains(userB, "while-you-were-away")) {
                missedDelivered = true;
                break;
            }
            Thread.sleep(300);
        }

        assertThat(missedDelivered).isTrue();
        sessionA.close();
    }

    // --- helpers ---

    private WebSocketSession connect(int port, String userId, CollectingHandler handler) throws Exception {
        String token = JWT.issueToken(userId);
        return new StandardWebSocketClient()
                .execute(handler, "ws://localhost:" + port + "/ws?token=" + token)
                .get(5, TimeUnit.SECONDS);
    }

    private static String json(String recipientId, String text) throws Exception {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("recipientId", recipientId);
        body.put("text", text);
        return MAPPER.writeValueAsString(body);
    }

    private boolean isOnline(String userId) {
        JsonNode status = RestClient.create()
                .get().uri("http://localhost:" + cmPort + "/api/connections/{id}/online", userId)
                .retrieve().body(JsonNode.class);
        return status != null && status.get("online").asBoolean();
    }

    private boolean homepageContains(String userId, String text) {
        JsonNode messages = RestClient.create()
                .get().uri("http://localhost:" + chPort + "/api/chat/homepage?userId={id}", userId)
                .retrieve().body(JsonNode.class);
        if (messages == null) {
            return false;
        }
        for (JsonNode message : messages) {
            if (text.equals(message.get("text").asText())) {
                return true;
            }
        }
        return false;
    }

    private static void waitUntil(BooleanSupplier condition, Duration timeout) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(200);
        }
        throw new AssertionError("Condition not met within " + timeout);
    }

    private static int port(ConfigurableApplicationContext context) {
        return Integer.parseInt(context.getEnvironment().getProperty("local.server.port", "0"));
    }

    private static final class CollectingHandler extends TextWebSocketHandler {
        private final BlockingQueue<String> queue = new LinkedBlockingQueue<>();

        @Override
        protected void handleTextMessage(WebSocketSession session, TextMessage message) {
            queue.add(message.getPayload());
        }

        @Override
        public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
            // no-op
        }
    }
}
