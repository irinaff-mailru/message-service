package com.messaging.ms.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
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

@Testcontainers
class MessageProducerIT {

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.1");

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void publishesEnvelopeToInstanceTopic() {
        MessageProducer producer = new MessageProducer(kafkaTemplate());
        MessageEnvelope envelope =
                new MessageEnvelope("m1", "alice", "bob", "hi", Instant.now());

        producer.publish("test", envelope);

        try (Consumer<String, MessageEnvelope> consumer = consumer()) {
            consumer.subscribe(List.of(MessageProducer.topic("test")));
            ConsumerRecords<String, MessageEnvelope> records =
                    KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(15));

            assertThat(records.count()).isEqualTo(1);
            MessageEnvelope received = records.iterator().next().value();
            assertThat(received.messageId()).isEqualTo("m1");
            assertThat(received.recipientId()).isEqualTo("bob");
            assertThat(received.text()).isEqualTo("hi");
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
        config.put(ConsumerConfig.GROUP_ID_CONFIG, "message-producer-it");
        config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        JsonDeserializer<MessageEnvelope> valueDeserializer =
                new JsonDeserializer<>(MessageEnvelope.class, objectMapper, false);
        valueDeserializer.addTrustedPackages("*");
        return new DefaultKafkaConsumerFactory<>(
                config, new StringDeserializer(), valueDeserializer).createConsumer();
    }
}
