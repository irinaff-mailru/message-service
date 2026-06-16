package com.messaging.ms.service;

import com.messaging.ms.client.ChatHistoryClient;
import com.messaging.ms.client.ConnectionManagerClient;
import com.messaging.ms.kafka.MessageEnvelope;
import com.messaging.ms.kafka.MessageProducer;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Отправка личного сообщения: валидация -> сохранение в Chat History ->
 * lookup получателя -> при online публикация в Kafka-топик его инстанса,
 * при offline только сохранение.
 */
@Service
@RequiredArgsConstructor
public class MessageSendService {

    public static final int MAX_TEXT_LENGTH = 10_000;

    private final ChatHistoryClient chatHistoryClient;
    private final ConnectionManagerClient connectionManagerClient;
    private final MessageProducer messageProducer;

    public void send(String senderId, String recipientId, String text) {
        validate(recipientId, text);

        MessageEnvelope stored = chatHistoryClient.store(senderId, recipientId, text);

        connectionManagerClient.lookup(recipientId)
                .ifPresent(instanceId -> messageProducer.publish(instanceId, stored));
    }

    private void validate(String recipientId, String text) {
        if (recipientId == null || recipientId.isBlank()) {
            throw new InvalidMessageException("recipientId must not be blank");
        }
        if (text == null || text.isBlank()) {
            throw new InvalidMessageException("text must not be blank");
        }
        if (text.length() > MAX_TEXT_LENGTH) {
            throw new InvalidMessageException("text exceeds limit of " + MAX_TEXT_LENGTH + " characters");
        }
    }
}
