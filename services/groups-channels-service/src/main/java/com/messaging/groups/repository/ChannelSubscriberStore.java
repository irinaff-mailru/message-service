package com.messaging.groups.repository;

import java.util.List;

import com.messaging.groups.domain.ChannelSubscriberDocument;

/**
 * Порт хранилища подписчиков каналов. Реализацию выбирает активный профиль
 * ({@code mongo} / {@code postgres}).
 */
public interface ChannelSubscriberStore {

    ChannelSubscriberDocument save(ChannelSubscriberDocument subscriber);

    /** Подписчики канала. */
    List<ChannelSubscriberDocument> findByChannelId(String channelId);

    /** Каналы, на которые подписан пользователь. */
    List<ChannelSubscriberDocument> findByUserId(String userId);

    boolean existsByChannelIdAndUserId(String channelId, String userId);

    /** Только для тестов/обслуживания: полная очистка. */
    void deleteAll();
}
