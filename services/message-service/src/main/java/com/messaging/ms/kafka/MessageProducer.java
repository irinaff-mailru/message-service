package com.messaging.ms.kafka;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Публикует сообщение в Kafka-топик инстанса получателя ({@code ms-instance-<id>}).
 * Инстанс-получатель читает свой топик и пушит сообщение в сокет (Task 13).
 */
@Component
@RequiredArgsConstructor
public class MessageProducer {

    private final KafkaTemplate<String, MessageEnvelope> kafkaTemplate;

    public void publish(String instanceId, MessageEnvelope message) {
        kafkaTemplate.send(topic(instanceId), message.recipientId(), message);
    }

    public static String topic(String instanceId) {
        return "ms-instance-" + instanceId;
    }
}
