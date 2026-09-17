package com.project.order_and_delivery_management.notification.api.dto.request;

import com.project.order_and_delivery_management.core.constant.NotificationDevicePlatform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterNotificationDeviceRequest(
        @NotBlank
        @Size(max = 255)
        String firebaseInstallationId,

        @NotNull
        NotificationDevicePlatform platform
) {
}