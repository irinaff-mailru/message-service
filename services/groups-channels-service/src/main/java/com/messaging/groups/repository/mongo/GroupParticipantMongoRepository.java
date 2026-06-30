package com.messaging.groups.repository.mongo;

import com.messaging.groups.domain.GroupParticipantDocument;
import com.messaging.groups.repository.GroupParticipantStore;

import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * MongoDB-реализация {@link GroupParticipantStore}. Производные методы (findByGroupId,
 * findByUserId, existsByGroupIdAndUserId) Spring Data выводит из имён.
 */
public interface GroupParticipantMongoRepository
        extends MongoRepository<GroupParticipantDocument, String>, GroupParticipantStore {
}
