package com.messaging.groups.repository.jpa;

import java.util.Optional;
import java.util.UUID;

import com.messaging.groups.domain.GroupDocument;
import com.messaging.groups.repository.GroupStore;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** PostgreSQL/JPA-реализация {@link GroupStore}: маппит нейтральный {@code GroupDocument} ↔ {@link GroupEntity}. */
@Component
@Profile("postgres")
@RequiredArgsConstructor
public class GroupJpaStore implements GroupStore {

    private final GroupJpaRepository repository;

    @Override
    public GroupDocument save(GroupDocument group) {
        return toDocument(repository.save(toEntity(group)));
    }

    @Override
    public Optional<GroupDocument> findById(String groupId) {
        return repository.findById(groupId).map(GroupJpaStore::toDocument);
    }

    @Override
    public boolean existsById(String groupId) {
        return repository.existsById(groupId);
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }

    private static GroupEntity toEntity(GroupDocument d) {
        GroupEntity e = new GroupEntity();
        e.setId(d.getId() != null ? d.getId() : UUID.randomUUID().toString());
        e.setName(d.getName());
        e.setOwnerId(d.getOwnerId());
        e.setTimestamp(d.getTimestamp());
        return e;
    }

    private static GroupDocument toDocument(GroupEntity e) {
        GroupDocument d = new GroupDocument();
        d.setId(e.getId());
        d.setName(e.getName());
        d.setOwnerId(e.getOwnerId());
        d.setTimestamp(e.getTimestamp());
        return d;
    }
}
