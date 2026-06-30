package com.messaging.groups.repository.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * JPA-сущность участника группы. Уникальная пара (group_id, user_id) —
 * аналог compound-индекса в Mongo.
 */
@Entity
@Table(name = "group_participants",
        uniqueConstraints = @UniqueConstraint(name = "uq_group_user", columnNames = {"group_id", "user_id"}))
@Getter
@Setter
public class GroupParticipantEntity {

    @Id
    private String id;

    @Column(name = "group_id")
    private String groupId;

    @Column(name = "user_id")
    private String userId;
}
