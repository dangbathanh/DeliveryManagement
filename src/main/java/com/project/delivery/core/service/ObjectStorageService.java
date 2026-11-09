package com.project.delivery.core.service;

import com.project.delivery.core.model.PresignedObjectUrl;

import java.io.InputStream;
import java.time.Duration;

public interface ObjectStorageService {

    void upload(String objectKey, InputStream inputStream, long contentLength, String contentType);

    void move(String sourceObjectKey, String targetObjectKey);

    void delete(String objectKey);

    PresignedObjectUrl createPresignedGetUrl(String objectKey, Duration ttl);
}