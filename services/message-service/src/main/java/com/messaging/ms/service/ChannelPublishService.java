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
 * Публикация в канал (анти-fan-out хранения): сообщение сохраняется в Chat History
 * <b>один раз</b> с channel_id; fan-out делается только для push-уведомлений активным
 * (онлайн) подписчикам через Kafka. Офлайн-подписчики дозабирают по offset (read-pointer),
 * благодаря чему канал масштабируется без копий сообщения на каждого подписчика.
 */
@Service
@RequiredArgsConstructor
public class ChannelPublishService {

    public static final int MAX_TEXT_LENGTH = 10_000;

    private final ChatHistoryClient chatHistoryClient;
    private final ConnectionManagerClient connectionManagerClient;
    private final GroupsChannelsClient groupsChannelsClient;
    private final MessageProducer messageProducer;

    public void publish(String senderId, String channelId, String text) {
        validate(channelId, text);

        // Хранение один раз, без копий на пользователя.
        MessageEnvelope stored = chatHistoryClient.storeChannelMessage(senderId, channelId, text);

        // Push только активным подписчикам; read-pointer продвигается при live-доставке.
        List<String> subscribers = groupsChannelsClient.getChannelSubscribers(channelId);
        for (String subscriberId : subscribers) {
            if (subscriberId.equals(senderId)) {
                continue;
            }
            connectionManagerClient.lookup(subscriberId).ifPresent(instanceId -> {
                messageProducer.publish(instanceId, channelPush(stored, subscriberId));
                chatHistoryClient.advanceReadPointer(subscriberId, channelId, stored.messageId());
            });
        }
    }

    /** Push-копия события «новое сообщение в канале» для конкретного онлайн-подписчика. */
    private MessageEnvelope channelPush(MessageEnvelope stored, String subscriberId) {
        return new MessageEnvelope(
                stored.messageId(),
                stored.senderId(),
                subscriberId,
                null,
                stored.channelId(),
                stored.text(),
                stored.timestamp());
    }

    private void validate(String channelId, String text) {
        if (channelId == null || channelId.isBlank()) {
            throw new InvalidMessageException("channelId must not be blank");
        }
        if (text == null || text.isBlank()) {
            throw new InvalidMessageException("text must not be blank");
        }
        if (text.length() > MAX_TEXT_LENGTH) {
            throw new InvalidMessageException("text exceeds limit of " + MAX_TEXT_LENGTH + " characters");
        }
    }
}
