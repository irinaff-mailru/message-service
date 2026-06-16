package com.messaging.ms.client;

import com.messaging.ms.kafka.MessageEnvelope;

/** Хранение сообщений в Chat History. Реализации: REST и gRPC. */
public interface MessageStore {

    MessageEnvelope store(String senderId, String recipientId, String text);

    MessageEnvelope storeGroupMessage(String senderId, String recipientId, String groupId, String text);

    MessageEnvelope storeChannelMessage(String senderId, String channelId, String text);

    void advanceReadPointer(String userId, String channelId, String lastReadMessageId);
}
