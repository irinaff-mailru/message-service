package com.messaging.user.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

@Testcontainers
class AvatarStorageIT {

    private static final String BUCKET = "avatars";

    @Container
    static MinIOContainer minio = new MinIOContainer("minio/minio:RELEASE.2024-10-13T13-34-11Z");

    private static S3Client s3Client;
    private static AvatarStorage avatarStorage;

    @BeforeAll
    static void setUp() {
        s3Client = S3Client.builder()
                .endpointOverride(URI.create(minio.getS3URL()))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(minio.getUserName(), minio.getPassword())))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
        s3Client.createBucket(CreateBucketRequest.builder().bucket(BUCKET).build());

        AvatarStorageProperties properties = new AvatarStorageProperties(
                minio.getS3URL(), "us-east-1", minio.getUserName(), minio.getPassword(),
                BUCKET, minio.getS3URL());
        avatarStorage = new AvatarStorage(s3Client, properties);
    }

    @AfterAll
    static void tearDown() {
        if (s3Client != null) {
            s3Client.close();
        }
    }

    @Test
    void uploadsAvatarAndReturnsReadableUrl() {
        UUID userId = UUID.randomUUID();
        byte[] content = "avatar-bytes".getBytes(StandardCharsets.UTF_8);

        String url = avatarStorage.upload(userId, content, "image/png");

        assertThat(url).contains(BUCKET).contains(userId.toString());

        ResponseBytes<?> stored = s3Client.getObjectAsBytes(
                GetObjectRequest.builder().bucket(BUCKET).key("avatars/" + userId).build());
        assertThat(stored.asByteArray()).isEqualTo(content);
    }
}
