package com.messaging.groups.repository;

import java.util.List;

import com.messaging.groups.domain.ChannelSubscriberDocument;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChannelSubscriberRepository extends MongoRepository<ChannelSubscriberDocument, String> {

    /** Подписчики канала. */
    List<ChannelSubscriberDocument> findByChannelId(String channelId);

    /** Каналы, на которые подписан пользователь. */
    List<ChannelSubscriberDocument> findByUserId(String userId);

    boolean existsByChannelIdAndUserId(String channelId, String userId);
}
