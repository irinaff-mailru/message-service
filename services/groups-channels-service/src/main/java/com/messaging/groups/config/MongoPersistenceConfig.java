package com.messaging.groups.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

/**
 * Persistence-слой на MongoDB. Активен под профилем {@code mongo} (по умолчанию).
 * Включает Spring Data Mongo-репозитории только из пакета {@code repository.mongo},
 * чтобы под профилем {@code postgres} они не поднимались.
 */
@Configuration
@Profile("mongo")
@EnableMongoRepositories(basePackages = "com.messaging.groups.repository.mongo")
public class MongoPersistenceConfig {
}
