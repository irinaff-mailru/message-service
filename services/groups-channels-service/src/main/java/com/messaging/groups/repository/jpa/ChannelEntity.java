package com.messaging.groups.repository.jpa;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * JPA-сущность канала (профиль postgres). Аналог {@code ChannelDocument}.
 */
@Entity
@Table(name = "channels")
@Getter
@Setter
public class ChannelEntity {

    @Id
    private String id;

    private String name;

    @Column(name = "owner_id")
    private String ownerId;

    @Column(name = "channel_url")
    private String channelUrl;

    @Column(name = "created_at")
    private Instant timestamp;
}
