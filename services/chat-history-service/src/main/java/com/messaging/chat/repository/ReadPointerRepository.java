package com.messaging.chat.repository;

import java.util.Optional;

import com.messaging.chat.domain.ReadPointerDocument;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface ReadPointerRepository extends MongoRepository<ReadPointerDocument, String> {

    Optional<ReadPointerDocument> findByUserIdAndChannelId(String userId, String channelId);
}
