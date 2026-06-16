package com.messaging.groups.repository;

import java.util.List;

import com.messaging.groups.domain.GroupParticipantDocument;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface GroupParticipantRepository extends MongoRepository<GroupParticipantDocument, String> {

    /** Участники группы. */
    List<GroupParticipantDocument> findByGroupId(String groupId);

    /** Группы, в которых состоит пользователь. */
    List<GroupParticipantDocument> findByUserId(String userId);

    boolean existsByGroupIdAndUserId(String groupId, String userId);
}
