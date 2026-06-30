package com.messaging.groups.repository;

import java.util.Optional;

import com.messaging.groups.domain.ChannelDocument;

/**
 * Порт хранилища каналов. Реализацию выбирает активный профиль
 * ({@code mongo} / {@code postgres}).
 */
public interface ChannelStore {

    ChannelDocument save(ChannelDocument channel);

    Optional<ChannelDocument> findById(String channelId);

    boolean existsById(String channelId);

    /** Только для тестов/обслуживания: полная очистка. */
    void deleteAll();
}
