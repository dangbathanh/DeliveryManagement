package com.project.delivery.notification.api.dto.response;

import com.project.delivery.core.constant.NotificationDevicePlatform;

import java.time.Instant;

public record NotificationDeviceResponse(
        Long deviceId,
        NotificationDevicePlatform platform,
        boolean active,
        Instant lastRegisteredAt
) {
}