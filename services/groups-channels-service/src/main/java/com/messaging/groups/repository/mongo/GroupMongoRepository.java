package com.messaging.groups.repository.mongo;

import com.messaging.groups.domain.GroupDocument;
import com.messaging.groups.repository.GroupStore;

import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * MongoDB-реализация {@link GroupStore}. Методы порта (save/findById/existsById/
 * deleteAll) предоставляет сам {@link MongoRepository} — отдельный адаптер не нужен.
 */
public interface GroupMongoRepository extends MongoRepository<GroupDocument, String>, GroupStore {
}
