package com.messaging.user.storage;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/** Загрузка аватаров в S3/MinIO и построение публичного URL (profile_url). */
@Component
@RequiredArgsConstructor
public class AvatarStorage {

    private final S3Client s3Client;
    private final AvatarStorageProperties properties;

    /**
     * Кладёт содержимое аватара в bucket и возвращает публичный URL объекта.
     *
     * @return URL для сохранения в {@code profile_url}
     */
    public String upload(UUID userId, byte[] content, String contentType) {
        String key = "avatars/" + userId;
        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(properties.bucket())
                        .key(key)
                        .contentType(contentType)
                        .build(),
                RequestBody.fromBytes(content)
        );
        return "%s/%s/%s".formatted(stripTrailingSlash(properties.publicUrl()), properties.bucket(), key);
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
