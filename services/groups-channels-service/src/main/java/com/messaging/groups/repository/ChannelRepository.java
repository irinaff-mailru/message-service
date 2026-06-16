package com.messaging.groups.repository;

import com.messaging.groups.domain.ChannelDocument;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChannelRepository extends MongoRepository<ChannelDocument, String> {
}
