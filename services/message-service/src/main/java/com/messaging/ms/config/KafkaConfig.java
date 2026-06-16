package com.messaging.ms.config;

import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.messaging.ms.kafka.MessageEnvelope;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

@Configuration
public class KafkaConfig {

    /**
     * ProducerFactory с JsonSerializer на основе Spring-овского ObjectMapper
     * (с JavaTimeModule), чтобы корректно сериализовать {@link java.time.Instant}.
     */
    @Bean
    public ProducerFactory<String, MessageEnvelope> producerFactory(
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
            ObjectMapper objectMapper) {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        return new DefaultKafkaProducerFactory<>(
                config, new StringSerializer(), new JsonSerializer<>(objectMapper));
    }

    @Bean
    public KafkaTemplate<String, MessageEnvelope> kafkaTemplate(
            ProducerFactory<String, MessageEnvelope> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }
}
