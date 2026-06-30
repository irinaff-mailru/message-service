package com.messaging.groups.repository;

import java.util.List;

import com.messaging.groups.domain.GroupParticipantDocument;

/**
 * Порт хранилища участников групп. Реализацию выбирает активный профиль
 * ({@code mongo} / {@code postgres}).
 */
public interface GroupParticipantStore {

    GroupParticipantDocument save(GroupParticipantDocument participant);

    /** Участники группы. */
    List<GroupParticipantDocument> findByGroupId(String groupId);

    /** Группы, в которых состоит пользователь. */
    List<GroupParticipantDocument> findByUserId(String userId);

    boolean existsByGroupIdAndUserId(String groupId, String userId);

    /** Только для тестов/обслуживания: полная очистка. */
    void deleteAll();
}
