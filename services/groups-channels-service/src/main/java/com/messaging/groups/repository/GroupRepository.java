package com.messaging.groups.repository;

import com.messaging.groups.domain.GroupDocument;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface GroupRepository extends MongoRepository<GroupDocument, String> {
}
