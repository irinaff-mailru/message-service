package com.messaging.ms.kafka;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import com.messaging.ms.ws.SocketRegistry;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

// groups-channels-service (testImplementation) тянет JPA+Liquibase на общий тест-classpath;
// message-service реляционную БД не использует — гасим её autoconfig, иначе DataSource требует URL.
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.liquibase.LiquibaseAutoConfiguration"
})
@Testcontainers
class MessageConsumerIT {

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.1");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("message.instance-id", () -> "test");
    }

    @MockBean
    private SocketRegistry socketRegistry;

    @Autowired
    private MessageProducer messageProducer;

    @Test
    void deliversMessageToLocalSession() throws Exception {
        WebSocketSession session = Mockito.mock(WebSocketSession.class);
        when(session.isOpen()).thenReturn(true);
        when(socketRegistry.get("bob")).thenReturn(Optional.of(session));

        MessageEnvelope envelope =
                new MessageEnvelope("m1", "alice", "bob", "hello", Instant.now());
        messageProducer.publish("test", envelope);

        verify(session, timeout(20_000)).sendMessage(any(TextMessage.class));
    }

    @Test
    void ignoresMessageWhenNoLocalSession() {
        when(socketRegistry.get("charlie")).thenReturn(Optional.empty());

        messageProducer.publish("test",
                new MessageEnvelope("m2", "alice", "charlie", "hi", Instant.now()));

        // Достаточно убедиться, что обработка не падает: get вызывается консьюмером.
        verify(socketRegistry, timeout(20_000)).get("charlie");
    }
}
