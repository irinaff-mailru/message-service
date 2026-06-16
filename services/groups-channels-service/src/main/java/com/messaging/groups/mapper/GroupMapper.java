package com.messaging.groups.mapper;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import com.messaging.groups.api.model.Group;
import com.messaging.groups.domain.GroupDocument;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface GroupMapper {

    @Mapping(target = "groupId", source = "document.id")
    @Mapping(target = "name", source = "document.name")
    @Mapping(target = "ownerId", source = "document.ownerId")
    @Mapping(target = "timestamp", source = "document.timestamp")
    @Mapping(target = "participantIds", source = "participantIds")
    Group toDto(GroupDocument document, List<String> participantIds);

    default OffsetDateTime map(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }
}
