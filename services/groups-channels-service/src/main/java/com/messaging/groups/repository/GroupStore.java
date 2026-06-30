package com.messaging.groups.repository;

import java.util.Optional;

import com.messaging.groups.domain.GroupDocument;

/**
 * Порт хранилища групп. Сервисы зависят от этого интерфейса, а не от конкретной
 * БД — реализацию выбирает активный профиль ({@code mongo} / {@code postgres}).
 */
public interface GroupStore {

    GroupDocument save(GroupDocument group);

    Optional<GroupDocument> findById(String groupId);

    boolean existsById(String groupId);

    /** Только для тестов/обслуживания: полная очистка. */
    void deleteAll();
}
