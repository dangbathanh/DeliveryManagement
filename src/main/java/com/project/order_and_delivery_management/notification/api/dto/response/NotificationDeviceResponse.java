package com.project.order_and_delivery_management.notification.api.dto.response;

import com.project.order_and_delivery_management.core.constant.NotificationDevicePlatform;

import java.time.Instant;

public record NotificationDeviceResponse(
        Long deviceId,
        NotificationDevicePlatform platform,
        boolean active,
        Instant lastRegisteredAt
) {
}