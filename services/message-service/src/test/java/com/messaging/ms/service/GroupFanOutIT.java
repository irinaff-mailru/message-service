package com.messaging.ms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.messaging.ms.client.ChatHistoryClient;
import com.messaging.ms.client.ConnectionManagerClient;
import com.messaging.ms.client.GroupsChannelsClient;
import com.messaging.ms.kafka.MessageEnvelope;
import com.messaging.ms.kafka.MessageProducer;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Групповая рассылка: онлайн-участники на разных инстансах получают сообщение в
 * свои Kafka-топики ({@code ms-instance-<id>}); офлайн-участник push не получает.
 */
@Testcontainers
class GroupFanOutIT {

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.1");

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void fansOutGroupMessageToMultipleInstanceTopics() {
        ChatHistoryClient chatHistoryClient = mock(ChatHistoryClient.class);
        ConnectionManagerClient connectionManagerClient = mock(ConnectionManagerClient.class);
        GroupsChannelsClient groupsChannelsClient = mock(GroupsChannelsClient.class);
        MessageProducer producer = new MessageProducer(kafkaTemplate());
        MessageSendService service = new MessageSendService(
                chatHistoryClient, connectionManagerClient, groupsChannelsClient, producer);

        when(groupsChannelsClient.getGroupUsers("g1")).thenReturn(List.of("alice", "bob", "carol", "dave"));
        when(chatHistoryClient.storeGroupMessage(eq("alice"), eq("bob"), eq("g1"), eq("hey")))
                .thenReturn(new MessageEnvelope("mb", "alice", "bob", "g1", null, "hey", Instant.now()));
        when(chatHistoryClient.storeGroupMessage(eq("alice"), eq("carol"), eq("g1"), eq("hey")))
                .thenReturn(new MessageEnvelope("mc", "alice", "carol", "g1", null, "hey", Instant.now()));
        when(chatHistoryClient.storeGroupMessage(eq("alice"), eq("dave"), eq("g1"), eq("hey")))
                .thenReturn(new MessageEnvelope("md", "alice", "dave", "g1", null, "hey", Instant.now()));
        // bob и carol онлайн на разных инстансах, dave офлайн
        when(connectionManagerClient.lookup("bob")).thenReturn(Optional.of("inst-b"));
        when(connectionManagerClient.lookup("carol")).thenReturn(Optional.of("inst-c"));
        when(connectionManagerClient.lookup("dave")).thenReturn(Optional.empty());

        service.sendToGroup("alice", "g1", "hey");

        try (Consumer<String, MessageEnvelope> consumer = consumer()) {
            consumer.subscribe(List.of(
                    MessageProducer.topic("inst-b"),
                    MessageProducer.topic("inst-c"),
                    MessageProducer.topic("inst-d")));
            ConsumerRecords<String, MessageEnvelope> records =
                    KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(15));

            Map<String, MessageEnvelope> byTopic = new HashMap<>();
            for (ConsumerRecord<String, MessageEnvelope> record : records) {
                byTopic.put(record.topic(), record.value());
            }

            // dave офлайн -> в его топик ничего не ушло
            assertThat(byTopic).containsOnlyKeys(
                    MessageProducer.topic("inst-b"), MessageProducer.topic("inst-c"));
            assertThat(byTopic.get(MessageProducer.topic("inst-b")).recipientId()).isEqualTo("bob");
            assertThat(byTopic.get(MessageProducer.topic("inst-c")).recipientId()).isEqualTo("carol");
            assertThat(byTopic.get(MessageProducer.topic("inst-b")).groupId()).isEqualTo("g1");
        }
    }

    private KafkaTemplate<String, MessageEnvelope> kafkaTemplate() {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        ProducerFactory<String, MessageEnvelope> factory = new DefaultKafkaProducerFactory<>(
                config, new StringSerializer(), new JsonSerializer<>(objectMapper));
        return new KafkaTemplate<>(factory);
    }

    private Consumer<String, MessageEnvelope> consumer() {
        Map<String, Object> config = new HashMap<>();
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        config.put(ConsumerConfig.GROUP_ID_CONFIG, "group-fanout-it");
        config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        JsonDeserializer<MessageEnvelope> valueDeserializer =
                new JsonDeserializer<>(MessageEnvelope.class, objectMapper, false);
        valueDeserializer.addTrustedPackages("*");
        return new DefaultKafkaConsumerFactory<>(
                config, new StringDeserializer(), valueDeserializer).createConsumer();
    }
}
