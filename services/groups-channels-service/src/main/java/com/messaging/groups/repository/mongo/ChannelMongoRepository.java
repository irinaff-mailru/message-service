package com.messaging.groups.repository.mongo;

import com.messaging.groups.domain.ChannelDocument;
import com.messaging.groups.repository.ChannelStore;

import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * MongoDB-реализация {@link ChannelStore}. Методы порта предоставляет сам
 * {@link MongoRepository}.
 */
public interface ChannelMongoRepository extends MongoRepository<ChannelDocument, String>, ChannelStore {
}
