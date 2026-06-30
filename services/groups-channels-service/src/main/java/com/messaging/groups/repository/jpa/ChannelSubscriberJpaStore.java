package com.messaging.groups.repository.jpa;

import java.util.List;
import java.util.UUID;

import com.messaging.groups.domain.ChannelSubscriberDocument;
import com.messaging.groups.repository.ChannelSubscriberStore;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** PostgreSQL/JPA-реализация {@link ChannelSubscriberStore}. */
@Component
@Profile("postgres")
@RequiredArgsConstructor
public class ChannelSubscriberJpaStore implements ChannelSubscriberStore {

    private final ChannelSubscriberJpaRepository repository;

    @Override
    public ChannelSubscriberDocument save(ChannelSubscriberDocument subscriber) {
        return toDocument(repository.save(toEntity(subscriber)));
    }

    @Override
    public List<ChannelSubscriberDocument> findByChannelId(String channelId) {
        return repository.findByChannelId(channelId).stream().map(ChannelSubscriberJpaStore::toDocument).toList();
    }

    @Override
    public List<ChannelSubscriberDocument> findByUserId(String userId) {
        return repository.findByUserId(userId).stream().map(ChannelSubscriberJpaStore::toDocument).toList();
    }

    @Override
    public boolean existsByChannelIdAndUserId(String channelId, String userId) {
        return repository.existsByChannelIdAndUserId(channelId, userId);
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }

    private static ChannelSubscriberEntity toEntity(ChannelSubscriberDocument d) {
        ChannelSubscriberEntity e = new ChannelSubscriberEntity();
        e.setId(d.getId() != null ? d.getId() : UUID.randomUUID().toString());
        e.setChannelId(d.getChannelId());
        e.setUserId(d.getUserId());
        return e;
    }

    private static ChannelSubscriberDocument toDocument(ChannelSubscriberEntity e) {
        ChannelSubscriberDocument d = new ChannelSubscriberDocument();
        d.setId(e.getId());
        d.setChannelId(e.getChannelId());
        d.setUserId(e.getUserId());
        return d;
    }
}
