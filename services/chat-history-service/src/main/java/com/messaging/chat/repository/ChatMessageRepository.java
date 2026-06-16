package com.messaging.chat.repository;

import java.util.List;

import com.messaging.chat.domain.ChatMessageDocument;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChatMessageRepository extends MongoRepository<ChatMessageDocument, String> {

    /** Пропущенные сообщения получателя, по возрастанию времени. */
    List<ChatMessageDocument> findByRecipientIdAndDeliveredFalseOrderByTimestampAsc(String recipientId);
}
