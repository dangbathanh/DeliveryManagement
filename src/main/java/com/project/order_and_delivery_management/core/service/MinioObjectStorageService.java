package com.project.order_and_delivery_management.core.service;

import com.project.order_and_delivery_management.core.config.MinioProperties;
import com.project.order_and_delivery_management.core.exception.ObjectStorageException;
import com.project.order_and_delivery_management.core.model.PresignedObjectUrl;
import io.minio.*;
import io.minio.Http.Method;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;

import static com.project.order_and_delivery_management.core.constant.BaseConstant.MAX_PRESIGNED_EXPIRY_SECONDS;

@Service
@RequiredArgsConstructor
public class MinioObjectStorageService implements ObjectStorageService {



    @Qualifier("minioOperationClient")
    private final MinioClient minioOperationClient;

    @Qualifier("minioPresignClient")
    private final MinioClient minioPresignClient;

    private final MinioProperties minioProperties;

    @Override
    public void upload(String objectKey, InputStream inputStream, long contentLength, String contentType) {
        validateObjectKey(objectKey);

        if (inputStream == null) {
            throw new IllegalArgumentException("Input stream must not be null");
        }

        if (contentLength <= 0) {
            throw new IllegalArgumentException("Content length must be greater than zero");
        }

        if (contentType == null || contentType.isBlank()) {
            throw new IllegalArgumentException("Content type must not be blank");
        }

        try {
            minioOperationClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioProperties.getBucketName())
                            .object(objectKey)
                            .stream(inputStream, contentLength, -1L)
                            .contentType(contentType)
                            .build()
            );
        } catch (Exception exception) {
            throw new ObjectStorageException("Object storage upload failed", exception);
        }
    }

    @Override
    public void move(String sourceObjectKey, String targetObjectKey) {
        validateObjectKey(sourceObjectKey);
        validateObjectKey(targetObjectKey);

        if (sourceObjectKey.equals(targetObjectKey)) {
            throw new IllegalArgumentException("Source and target object keys must be different");
        }

        try {
            minioOperationClient.copyObject(
                    CopyObjectArgs.builder()
                            .bucket(minioProperties.getBucketName())
                            .object(targetObjectKey)
                            .source(
                                    SourceObject.builder()
                                            .bucket(minioProperties.getBucketName())
                                            .object(sourceObjectKey)
                                            .build()
                            )
                            .build()
            );

            minioOperationClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioProperties.getBucketName())
                            .object(sourceObjectKey)
                            .build()
            );
        } catch (Exception exception) {
            throw new ObjectStorageException("Object storage move failed", exception);
        }
    }

    @Override
    public void delete(String objectKey) {
        validateObjectKey(objectKey);

        try {
            minioOperationClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioProperties.getBucketName())
                            .object(objectKey)
                            .build()
            );
        } catch (Exception exception) {
            throw new ObjectStorageException("Object storage delete failed", exception);
        }
    }

    @Override
    public PresignedObjectUrl createPresignedGetUrl(String objectKey, Duration ttl) {
        validateObjectKey(objectKey);

        int expirySeconds = validateAndConvertExpiry(ttl);
        Instant issuedAt = Instant.now();

        try {
            String url = minioPresignClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(minioProperties.getBucketName())
                            .object(objectKey)
                            .expiry(expirySeconds)
                            .build()
            );

            return new PresignedObjectUrl(url, issuedAt.plusSeconds(expirySeconds));
        } catch (Exception exception) {
            throw new ObjectStorageException("Cannot create presigned object URL", exception);
        }
    }

    private int validateAndConvertExpiry(Duration ttl) {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("Presigned URL TTL must be greater than zero");
        }

        long expirySeconds = ttl.getSeconds();

        if (expirySeconds == 0 || expirySeconds > MAX_PRESIGNED_EXPIRY_SECONDS) {
            throw new IllegalArgumentException(
                    "Presigned URL TTL must be between 1 second and 7 days"
            );
        }

        return Math.toIntExact(expirySeconds);
    }

    private void validateObjectKey(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("Object key must not be blank");
        }
    }
}