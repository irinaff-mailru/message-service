package com.messaging.chat.domain;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Указатель прочитанного для канала: offset последнего прочитанного сообщения
 * пользователя в канале. Анти-fan-out — на пользователя хранится только указатель,
 * а не копии сообщений.
 */
@Document(collection = "read_pointers")
@CompoundIndex(name = "uniq_user_channel", def = "{'userId': 1, 'channelId': 1}", unique = true)
@Getter
@Setter
public class ReadPointerDocument {

    @Id
    private String id;

    private String userId;

    private String channelId;

    /** _id последнего прочитанного сообщения канала (null — ещё ничего не прочитано). */
    private String lastReadMessageId;
}
