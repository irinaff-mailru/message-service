package com.messaging.ms.kafka;

import java.time.Instant;

/**
 * Полезная нагрузка сообщения: сохраняется в Chat History и передаётся через Kafka.
 * {@code groupId} заполнен для групповых сообщений, {@code channelId} — для сообщений канала;
 * для личных оба null.
 */
public record MessageEnvelope(
        String messageId,
        String senderId,
        String recipientId,
        String groupId,
        String channelId,
        String text,
        Instant timestamp
) {

    /** Личное сообщение (без group/channel). */
    public MessageEnvelope(String messageId, String senderId, String recipientId, String text, Instant timestamp) {
        this(messageId, senderId, recipientId, null, null, text, timestamp);
    }
}
