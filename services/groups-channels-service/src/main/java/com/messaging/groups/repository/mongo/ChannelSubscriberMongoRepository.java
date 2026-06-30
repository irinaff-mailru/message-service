package com.messaging.groups.repository.mongo;

import com.messaging.groups.domain.ChannelSubscriberDocument;
import com.messaging.groups.repository.ChannelSubscriberStore;

import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * MongoDB-реализация {@link ChannelSubscriberStore}. Производные методы
 * (findByChannelId, findByUserId, existsByChannelIdAndUserId) Spring Data выводит из имён.
 */
public interface ChannelSubscriberMongoRepository
        extends MongoRepository<ChannelSubscriberDocument, String>, ChannelSubscriberStore {
}
