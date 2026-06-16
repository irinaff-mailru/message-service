package com.messaging.ms.kafka;

import java.time.Instant;

/** Полезная нагрузка личного сообщения: сохраняется в Chat History и передаётся через Kafka. */
public record MessageEnvelope(
        String messageId,
        String senderId,
        String recipientId,
        String text,
        Instant timestamp
) {
}
