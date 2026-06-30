package com.messaging.groups.repository.jpa;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChannelSubscriberJpaRepository extends JpaRepository<ChannelSubscriberEntity, String> {

    List<ChannelSubscriberEntity> findByChannelId(String channelId);

    List<ChannelSubscriberEntity> findByUserId(String userId);

    boolean existsByChannelIdAndUserId(String channelId, String userId);
}
