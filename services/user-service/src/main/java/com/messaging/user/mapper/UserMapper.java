package com.messaging.user.mapper;

import com.messaging.user.api.model.UserSummary;
import com.messaging.user.domain.User;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Маппинг сущности User в наружные OpenAPI-DTO (сущности наружу не отдаём). */
@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "userId", source = "id")
    UserSummary toSummary(User user);
}
