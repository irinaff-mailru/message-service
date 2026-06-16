package com.messaging.groups.domain;

import java.time.Instant;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Группа. Имя класса с суффиксом Document, чтобы не путать с одноимённой
 * OpenAPI-моделью {@code com.messaging.groups.api.model.Group}.
 */
@Document(collection = "groups")
@Getter
@Setter
public class GroupDocument {

    /** group_id. */
    @Id
    private String id;

    private String name;

    private String ownerId;

    private Instant timestamp;
}
