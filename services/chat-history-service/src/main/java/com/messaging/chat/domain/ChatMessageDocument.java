package com.messaging.chat.domain;

import java.time.Instant;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Личное сообщение в истории. Имя класса с суффиксом Document, чтобы не путать
 * с одноимённой OpenAPI-моделью {@code com.messaging.chat.api.model.ChatMessage}.
 */
@Document(collection = "chat_messages")
@CompoundIndex(name = "idx_recipient_message", def = "{'recipientId': 1, '_id': 1}")
@CompoundIndex(name = "idx_recipient_undelivered", def = "{'recipientId': 1, 'delivered': 1, 'timestamp': 1}")
@CompoundIndex(name = "idx_group_message", def = "{'groupId': 'hashed', '_id': 1}")
@CompoundIndex(name = "idx_channel_message", def = "{'channelId': 'hashed', '_id': 1}")
@Getter
@Setter
public class ChatMessageDocument {

    @Id
    private String id;

    private String senderId;

    /** Получатель личного/группового сообщения. Для сообщений канала пуст. */
    private String recipientId;

    /** Заполнено для группового сообщения (хранится копия на получателя). */
    private String groupId;

    /** Заполнено для сообщения канала (хранится один раз, без копий на пользователя). */
    private String channelId;

    private String text;

    private Instant timestamp;

    /** false = пропущенное (ещё не выдано через getHomepage / не доставлено в сокет). */
    private boolean delivered;
}
