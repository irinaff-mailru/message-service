package com.messaging.groups.repository.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * JPA-сущность подписчика канала. Уникальная пара (channel_id, user_id) —
 * аналог compound-индекса в Mongo.
 */
@Entity
@Table(name = "channel_subscribers",
        uniqueConstraints = @UniqueConstraint(name = "uq_channel_user", columnNames = {"channel_id", "user_id"}))
@Getter
@Setter
public class ChannelSubscriberEntity {

    @Id
    private String id;

    @Column(name = "channel_id")
    private String channelId;

    @Column(name = "user_id")
    private String userId;
}
