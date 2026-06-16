package com.messaging.user.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Конфигурация S3/MinIO для хранения аватаров.
 *
 * @param endpoint  URL S3-сервиса (MinIO), например http://localhost:9200
 * @param region    регион (для MinIO формальный, например us-east-1)
 * @param accessKey ключ доступа
 * @param secretKey секрет
 * @param bucket    bucket под аватары
 * @param publicUrl базовый URL для построения profile_url (часто совпадает с endpoint)
 */
@ConfigurationProperties(prefix = "storage.s3")
public record AvatarStorageProperties(
        String endpoint,
        String region,
        String accessKey,
        String secretKey,
        String bucket,
        String publicUrl
) {
}
