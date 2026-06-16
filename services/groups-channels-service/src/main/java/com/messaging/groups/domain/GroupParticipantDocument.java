package com.messaging.groups.domain;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.HashIndexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Участник группы (отдельная коллекция связей). Hash-индекс по groupId —
 * быстрый разброс по шардам при поиске участников. Уникальная пара (groupId, userId).
 */
@Document(collection = "group_participants")
@CompoundIndex(name = "uniq_group_user", def = "{'groupId': 1, 'userId': 1}", unique = true)
@Getter
@Setter
public class GroupParticipantDocument {

    @Id
    private String id;

    @HashIndexed
    private String groupId;

    private String userId;
}
