package com.messaging.groups.repository.jpa;

import java.util.Optional;
import java.util.UUID;

import com.messaging.groups.domain.ChannelDocument;
import com.messaging.groups.repository.ChannelStore;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** PostgreSQL/JPA-реализация {@link ChannelStore}. */
@Component
@Profile("postgres")
@RequiredArgsConstructor
public class ChannelJpaStore implements ChannelStore {

    private final ChannelJpaRepository repository;

    @Override
    public ChannelDocument save(ChannelDocument channel) {
        return toDocument(repository.save(toEntity(channel)));
    }

    @Override
    public Optional<ChannelDocument> findById(String channelId) {
        return repository.findById(channelId).map(ChannelJpaStore::toDocument);
    }

    @Override
    public boolean existsById(String channelId) {
        return repository.existsById(channelId);
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }

    private static ChannelEntity toEntity(ChannelDocument d) {
        ChannelEntity e = new ChannelEntity();
        e.setId(d.getId() != null ? d.getId() : UUID.randomUUID().toString());
        e.setName(d.getName());
        e.setOwnerId(d.getOwnerId());
        e.setChannelUrl(d.getChannelUrl());
        e.setTimestamp(d.getTimestamp());
        return e;
    }

    private static ChannelDocument toDocument(ChannelEntity e) {
        ChannelDocument d = new ChannelDocument();
        d.setId(e.getId());
        d.setName(e.getName());
        d.setOwnerId(e.getOwnerId());
        d.setChannelUrl(e.getChannelUrl());
        d.setTimestamp(e.getTimestamp());
        return d;
    }
}
