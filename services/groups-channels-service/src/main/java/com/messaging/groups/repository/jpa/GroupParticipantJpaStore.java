package com.messaging.groups.repository.jpa;

import java.util.List;
import java.util.UUID;

import com.messaging.groups.domain.GroupParticipantDocument;
import com.messaging.groups.repository.GroupParticipantStore;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** PostgreSQL/JPA-реализация {@link GroupParticipantStore}. */
@Component
@Profile("postgres")
@RequiredArgsConstructor
public class GroupParticipantJpaStore implements GroupParticipantStore {

    private final GroupParticipantJpaRepository repository;

    @Override
    public GroupParticipantDocument save(GroupParticipantDocument participant) {
        return toDocument(repository.save(toEntity(participant)));
    }

    @Override
    public List<GroupParticipantDocument> findByGroupId(String groupId) {
        return repository.findByGroupId(groupId).stream().map(GroupParticipantJpaStore::toDocument).toList();
    }

    @Override
    public List<GroupParticipantDocument> findByUserId(String userId) {
        return repository.findByUserId(userId).stream().map(GroupParticipantJpaStore::toDocument).toList();
    }

    @Override
    public boolean existsByGroupIdAndUserId(String groupId, String userId) {
        return repository.existsByGroupIdAndUserId(groupId, userId);
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }

    private static GroupParticipantEntity toEntity(GroupParticipantDocument d) {
        GroupParticipantEntity e = new GroupParticipantEntity();
        e.setId(d.getId() != null ? d.getId() : UUID.randomUUID().toString());
        e.setGroupId(d.getGroupId());
        e.setUserId(d.getUserId());
        return e;
    }

    private static GroupParticipantDocument toDocument(GroupParticipantEntity e) {
        GroupParticipantDocument d = new GroupParticipantDocument();
        d.setId(e.getId());
        d.setGroupId(e.getGroupId());
        d.setUserId(e.getUserId());
        return d;
    }
}
