package com.messaging.chat.mapper;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import com.messaging.chat.api.model.ChatMessage;
import com.messaging.chat.domain.ChatMessageDocument;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ChatMessageMapper {

    @Mapping(target = "messageId", source = "id")
    ChatMessage toDto(ChatMessageDocument document);

    default OffsetDateTime map(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }
}
