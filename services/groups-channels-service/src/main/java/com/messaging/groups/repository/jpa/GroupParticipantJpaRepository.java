package com.messaging.groups.repository.jpa;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupParticipantJpaRepository extends JpaRepository<GroupParticipantEntity, String> {

    List<GroupParticipantEntity> findByGroupId(String groupId);

    List<GroupParticipantEntity> findByUserId(String userId);

    boolean existsByGroupIdAndUserId(String groupId, String userId);
}
