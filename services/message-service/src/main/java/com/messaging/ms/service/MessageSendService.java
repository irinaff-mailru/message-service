package com.messaging.ms.service;

import java.util.List;

import com.messaging.ms.client.ChatHistoryClient;
import com.messaging.ms.client.ConnectionManagerClient;
import com.messaging.ms.client.GroupsChannelsClient;
import com.messaging.ms.kafka.MessageEnvelope;
import com.messaging.ms.kafka.MessageProducer;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Отправка сообщений: личных и групповых.
 * Личное: валидация -> сохранение в Chat History -> lookup получателя -> при online
 * публикация в Kafka-топик его инстанса, при offline только сохранение.
 * Групповое: состав из Groups &amp; Channels -> сохранение копии каждому получателю ->
 * push онлайн-участникам (offline только сохраняются).
 */
@Service
@RequiredArgsConstructor
public class MessageSendService {

    public static final int MAX_TEXT_LENGTH = 10_000;

    private final ChatHistoryClient chatHistoryClient;
    private final ConnectionManagerClient connectionManagerClient;
    private final GroupsChannelsClient groupsChannelsClient;
    private final MessageProducer messageProducer;

    public void send(String senderId, String recipientId, String text) {
        validate(recipientId, text);

        MessageEnvelope stored = chatHistoryClient.store(senderId, recipientId, text);

        connectionManagerClient.lookup(recipientId)
                .ifPresent(instanceId -> messageProducer.publish(instanceId, stored));
    }

    /**
     * Групповая рассылка: получателю-участнику (кроме отправителя) сохраняется копия
     * с group_id; онлайн-участникам делается push в Kafka-топик их инстанса.
     */
    public void sendToGroup(String senderId, String groupId, String text) {
        validateGroup(groupId, text);

        List<String> participants = groupsChannelsClient.getGroupUsers(groupId);
        for (String recipientId : participants) {
            if (recipientId.equals(senderId)) {
                continue;
            }
            MessageEnvelope stored = chatHistoryClient.storeGroupMessage(senderId, recipientId, groupId, text);
            connectionManagerClient.lookup(recipientId)
                    .ifPresent(instanceId -> messageProducer.publish(instanceId, stored));
        }
    }

    private void validate(String recipientId, String text) {
        if (recipientId == null || recipientId.isBlank()) {
            throw new InvalidMessageException("recipientId must not be blank");
        }
        validateText(text);
    }

    private void validateGroup(String groupId, String text) {
        if (groupId == null || groupId.isBlank()) {
            throw new InvalidMessageException("groupId must not be blank");
        }
        validateText(text);
    }

    private void validateText(String text) {
        if (text == null || text.isBlank()) {
            throw new InvalidMessageException("text must not be blank");
        }
        if (text.length() > MAX_TEXT_LENGTH) {
            throw new InvalidMessageException("text exceeds limit of " + MAX_TEXT_LENGTH + " characters");
        }
    }
}
