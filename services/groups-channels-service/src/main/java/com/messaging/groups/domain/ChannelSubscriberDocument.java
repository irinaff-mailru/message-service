package com.messaging.groups.domain;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.HashIndexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Подписчик канала (отдельная коллекция связей). Hash-индекс по channelId —
 * быстрый разброс по шардам при fan-out. Уникальная пара (channelId, userId).
 */
@Document(collection = "channel_subscribers")
@CompoundIndex(name = "uniq_channel_user", def = "{'channelId': 1, 'userId': 1}", unique = true)
@Getter
@Setter
public class ChannelSubscriberDocument {

    @Id
    private String id;

    @HashIndexed
    private String channelId;

    private String userId;
}
