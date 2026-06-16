package com.messaging.groups.domain;

import java.time.Instant;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Канал. Имя класса с суффиксом Document, чтобы не путать с одноимённой
 * OpenAPI-моделью {@code com.messaging.groups.api.model.Channel}.
 */
@Document(collection = "channels")
@Getter
@Setter
public class ChannelDocument {

    /** channel_id. */
    @Id
    private String id;

    private String name;

    private String ownerId;

    private String channelUrl;

    private Instant timestamp;
}
