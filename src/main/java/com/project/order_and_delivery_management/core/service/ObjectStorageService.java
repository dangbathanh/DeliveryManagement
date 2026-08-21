package com.project.order_and_delivery_management.core.service;

import com.project.order_and_delivery_management.core.model.PresignedObjectUrl;

import java.io.InputStream;
import java.time.Duration;

public interface ObjectStorageService {

    void upload(String objectKey, InputStream inputStream, long contentLength, String contentType);

    void move(String sourceObjectKey, String targetObjectKey);

    void delete(String objectKey);

    PresignedObjectUrl createPresignedGetUrl(String objectKey, Duration ttl);
}