package com.messaging.ms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
 * Публикация в канал: сообщение сохраняется один раз, push-fan-out уходит только в
 * Kafka-топики инстансов активных подписчиков; офлайн-подписчики push не получают.
 * (Гарантия единственного хранения в Mongo проверяется в chat-history
 * {@code ChatHistoryGroupChannelIT}.)
 */
@Testcontainers
class ChannelPublishIT {

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.1");

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void publishStoresOnceAndPushesToActiveSubscriberTopics() {
        ChatHistoryClient chatHistoryClient = mock(ChatHistoryClient.class);
        ConnectionManagerClient connectionManagerClient = mock(ConnectionManagerClient.class);
        GroupsChannelsClient groupsChannelsClient = mock(GroupsChannelsClient.class);
        MessageProducer producer = new MessageProducer(kafkaTemplate());
        ChannelPublishService service = new ChannelPublishService(
                chatHistoryClient, connectionManagerClient, groupsChannelsClient, producer);

        MessageEnvelope stored =
                new MessageEnvelope("cm1", "alice", null, null, "c1", "news", Instant.now());
        when(chatHistoryClient.storeChannelMessage("alice", "c1", "news")).thenReturn(stored);
        when(groupsChannelsClient.getChannelSubscribers("c1"))
                .thenReturn(List.of("alice", "bob", "carol", "dave"));
        when(connectionManagerClient.lookup("bob")).thenReturn(Optional.of("inst-b"));
        when(connectionManagerClient.lookup("carol")).thenReturn(Optional.of("inst-c"));
        when(connectionManagerClient.lookup("dave")).thenReturn(Optional.empty());

        service.publish("alice", "c1", "news");

        // хранение строго один раз
        verify(chatHistoryClient, times(1)).storeChannelMessage("alice", "c1", "news");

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

            assertThat(byTopic).containsOnlyKeys(
                    MessageProducer.topic("inst-b"), MessageProducer.topic("inst-c"));
            assertThat(byTopic.get(MessageProducer.topic("inst-b")).channelId()).isEqualTo("c1");
            assertThat(byTopic.get(MessageProducer.topic("inst-b")).recipientId()).isEqualTo("bob");
        }

        // read-pointer продвинут только активным подписчикам
        verify(chatHistoryClient).advanceReadPointer("bob", "c1", "cm1");
        verify(chatHistoryClient).advanceReadPointer("carol", "c1", "cm1");
        verify(chatHistoryClient, times(2)).advanceReadPointer(any(), eq("c1"), eq("cm1"));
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
        config.put(ConsumerConfig.GROUP_ID_CONFIG, "channel-publish-it");
        config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        JsonDeserializer<MessageEnvelope> valueDeserializer =
                new JsonDeserializer<>(MessageEnvelope.class, objectMapper, false);
        valueDeserializer.addTrustedPackages("*");
        return new DefaultKafkaConsumerFactory<>(
                config, new StringDeserializer(), valueDeserializer).createConsumer();
    }
}
