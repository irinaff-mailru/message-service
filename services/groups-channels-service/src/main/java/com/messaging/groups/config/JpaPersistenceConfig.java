package com.messaging.groups.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Persistence-слой на PostgreSQL/JPA. Активен под профилем {@code postgres}.
 * Сущности и репозитории/адаптеры — только из пакета {@code repository.jpa},
 * поэтому под профилем {@code mongo} JPA-слой не поднимается.
 */
@Configuration
@Profile("postgres")
@EnableJpaRepositories(basePackages = "com.messaging.groups.repository.jpa")
@EntityScan(basePackages = "com.messaging.groups.repository.jpa")
public class JpaPersistenceConfig {
}
