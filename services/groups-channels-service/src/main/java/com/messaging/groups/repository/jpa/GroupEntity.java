package com.messaging.groups.repository.jpa;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * JPA-сущность группы (таблица {@code chat_groups} — имя {@code groups}
 * зарезервировано в PostgreSQL). Аналог {@code GroupDocument} для профиля postgres.
 */
@Entity
@Table(name = "chat_groups")
@Getter
@Setter
public class GroupEntity {

    @Id
    private String id;

    private String name;

    @Column(name = "owner_id")
    private String ownerId;

    @Column(name = "created_at")
    private Instant timestamp;
}
