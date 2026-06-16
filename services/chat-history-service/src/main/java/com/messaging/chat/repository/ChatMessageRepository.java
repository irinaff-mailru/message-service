package com.messaging.chat.repository;

import java.util.List;

import com.messaging.chat.domain.ChatMessageDocument;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChatMessageRepository extends MongoRepository<ChatMessageDocument, String> {

    /** Пропущенные сообщения получателя (личные и групповые копии), по возрастанию времени. */
    List<ChatMessageDocument> findByRecipientIdAndDeliveredFalseOrderByTimestampAsc(String recipientId);

    /** Все сообщения канала по возрастанию _id (хранятся один раз, без копий на пользователя). */
    List<ChatMessageDocument> findByChannelIdOrderByIdAsc(String channelId);

    /** Сообщения канала после offset (last_read), по возрастанию _id. */
    List<ChatMessageDocument> findByChannelIdAndIdGreaterThanOrderByIdAsc(String channelId, String lastReadMessageId);
}
