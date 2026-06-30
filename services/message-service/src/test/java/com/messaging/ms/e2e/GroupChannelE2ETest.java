package com.messaging.ms.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.messaging.chat.ChatHistoryServiceApplication;
import com.messaging.chat.domain.ChatMessageDocument;
import com.messaging.chat.repository.ChatMessageRepository;
import com.messaging.common.security.JwtProperties;
import com.messaging.common.security.JwtService;
import com.messaging.connection.ConnectionManagerApplication;
import com.messaging.groups.GroupsChannelsApplication;
import com.messaging.ms.MessageServiceApplication;
import com.messaging.ms.service.ChannelPublishService;
import com.messaging.ms.service.MessageSendService;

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
 * Сквозные сценарии Phase 2: групповая рассылка и публикация в канал.
 * Поднимается реальная инфраструктура (Kafka, Redis, Mongo), Connection Manager,
 * Chat History, Groups &amp; Channels и два инстанса Message Service.
 *
 * <p>Группы: сообщение fan-out копией каждому участнику; онлайн получает push,
 * офлайн дозабирает через getHomepage.
 *
 * <p>Каналы (анти-fan-out хранения): сообщение сохраняется <b>один раз</b> с channel_id;
 * push делается только активным подписчикам, офлайн дозабирает по offset через getHomepage.
 */
@Testcontainers
class GroupChannelE2ETest {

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
    private static ConfigurableApplicationContext groupsChannels;
    private static ConfigurableApplicationContext ms1;
    private static ConfigurableApplicationContext ms2;

    private static int cmPort;
    private static int chPort;
    private static int gcPort;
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

        groupsChannels = run(GroupsChannelsApplication.class, Map.of(
                "server.port", "0",
                "spring.data.mongodb.uri", mongo.getReplicaSetUrl("groups_channels")));
        gcPort = port(groupsChannels);

        chatHistory = run(ChatHistoryServiceApplication.class, Map.of(
                "server.port", "0",
                "spring.data.mongodb.uri", mongo.getReplicaSetUrl("chat_history"),
                "groups-channels.base-url", "http://localhost:" + gcPort));
        chPort = port(chatHistory);

        ms1 = startMessageService("ms-1");
        ms1Port = port(ms1);
        ms2 = startMessageService("ms-2");
        ms2Port = port(ms2);
    }

    /**
     * groups-channels-service (testImplementation) тянет JPA+Liquibase на общий тест-classpath
     * этой JVM; ни одно приложение в E2E не использует реляционную БД (gc работает на mongo) —
     * гасим её autoconfig для всех поднимаемых приложений, иначе DataSource требует JDBC URL.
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
        for (ConfigurableApplicationContext ctx : new ConfigurableApplicationContext[]{
                ms2, ms1, chatHistory, groupsChannels, connectionManager}) {
            if (ctx != null) {
                ctx.close();
            }
        }
    }

    private static ConfigurableApplicationContext startMessageService(String instanceId) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("server.port", "0");
        properties.put("message.instance-id", instanceId);
        properties.put("spring.kafka.bootstrap-servers", kafka.getBootstrapServers());
        // Cache Aside Directory ходит в тот же Redis, что и connection-manager (ключи в неймспейсе gc:).
        properties.put("spring.data.redis.host", redis.getHost());
        properties.put("spring.data.redis.port", redis.getMappedPort(6379));
        properties.put("connection-manager.base-url", "http://localhost:" + cmPort);
        properties.put("chat-history.base-url", "http://localhost:" + chPort);
        properties.put("groups-channels.base-url", "http://localhost:" + gcPort);
        properties.put("security.jwt.secret", SECRET);
        properties.put("security.jwt.ttl", "PT1H");
        return run(MessageServiceApplication.class, properties);
    }

    @Test
    void groupBroadcastDeliversToOnlineAndQueuesForOffline() throws Exception {
        String sender = UUID.randomUUID().toString();
        String online = UUID.randomUUID().toString();
        String offline = UUID.randomUUID().toString();

        String groupId = createGroup("team", sender, List.of(sender, online, offline));

        CollectingHandler onlineHandler = new CollectingHandler();
        WebSocketSession onlineSession = connect(ms2Port, online, onlineHandler);
        waitUntil(() -> isOnline(online), Duration.ofSeconds(10));

        // offline-участник не подключается вовсе

        ms1.getBean(MessageSendService.class).sendToGroup(sender, groupId, "group-hello");

        // online-участник получает push с group_id
        String received = onlineHandler.queue.poll(15, TimeUnit.SECONDS);
        assertThat(received).isNotNull();
        JsonNode node = MAPPER.readTree(received);
        assertThat(node.get("text").asText()).isEqualTo("group-hello");
        assertThat(node.get("groupId").asText()).isEqualTo(groupId);

        // offline-участник дозабирает через homepage
        assertThat(homepageContains(offline, "group-hello")).isTrue();

        onlineSession.close();
    }

    @Test
    void channelPublishStoredOnceAndFannedOutToActiveSubscribers() throws Exception {
        String owner = UUID.randomUUID().toString();
        String online = UUID.randomUUID().toString();
        String offline = UUID.randomUUID().toString();

        String channelId = createChannel("news", owner);
        joinChannel(channelId, online);
        joinChannel(channelId, offline);

        CollectingHandler onlineHandler = new CollectingHandler();
        WebSocketSession onlineSession = connect(ms2Port, online, onlineHandler);
        waitUntil(() -> isOnline(online), Duration.ofSeconds(10));

        ms1.getBean(ChannelPublishService.class).publish(owner, channelId, "channel-hello");

        // активный подписчик получает push с channel_id
        String received = onlineHandler.queue.poll(15, TimeUnit.SECONDS);
        assertThat(received).isNotNull();
        JsonNode node = MAPPER.readTree(received);
        assertThat(node.get("text").asText()).isEqualTo("channel-hello");
        assertThat(node.get("channelId").asText()).isEqualTo(channelId);

        // офлайн-подписчик дозабирает по offset через homepage
        assertThat(homepageContains(offline, "channel-hello")).isTrue();

        // анти-fan-out: сообщение канала хранится РОВНО один раз, без копий на подписчика
        ChatMessageRepository repository = chatHistory.getBean(ChatMessageRepository.class);
        List<ChatMessageDocument> stored = repository.findByChannelIdOrderByIdAsc(channelId);
        assertThat(stored).hasSize(1);
        assertThat(stored.get(0).getRecipientId()).isNull();
        assertThat(stored.get(0).getText()).isEqualTo("channel-hello");

        onlineSession.close();
    }

    // --- helpers ---

    private String createGroup(String name, String ownerId, List<String> participantIds) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("ownerId", ownerId);
        body.put("participantIds", participantIds);
        JsonNode group = RestClient.create()
                .post().uri("http://localhost:" + gcPort + "/api/groups")
                .body(body).retrieve().body(JsonNode.class);
        return group.get("groupId").asText();
    }

    private String createChannel(String name, String ownerId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("ownerId", ownerId);
        JsonNode channel = RestClient.create()
                .post().uri("http://localhost:" + gcPort + "/api/channels")
                .body(body).retrieve().body(JsonNode.class);
        return channel.get("channelId").asText();
    }

    private void joinChannel(String channelId, String userId) {
        RestClient.create()
                .post().uri("http://localhost:" + gcPort + "/api/channels/{id}/subscribers", channelId)
                .body(Map.of("userId", userId)).retrieve().toBodilessEntity();
    }

    private WebSocketSession connect(int port, String userId, CollectingHandler handler) throws Exception {
        String token = JWT.issueToken(userId);
        return new StandardWebSocketClient()
                .execute(handler, "ws://localhost:" + port + "/ws?token=" + token)
                .get(5, TimeUnit.SECONDS);
    }

    private boolean isOnline(String userId) {
        JsonNode status = RestClient.create()
                .get().uri("http://localhost:" + cmPort + "/api/connections/{id}/online", userId)
                .retrieve().body(JsonNode.class);
        return status != null && status.get("online").asBoolean();
    }

    private boolean homepageContains(String userId, String text) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < deadline) {
            JsonNode messages = RestClient.create()
                    .get().uri("http://localhost:" + chPort + "/api/chat/homepage?userId={id}", userId)
                    .retrieve().body(JsonNode.class);
            if (messages != null) {
                for (JsonNode message : messages) {
                    if (text.equals(message.get("text").asText())) {
                        return true;
                    }
                }
            }
            Thread.sleep(300);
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
