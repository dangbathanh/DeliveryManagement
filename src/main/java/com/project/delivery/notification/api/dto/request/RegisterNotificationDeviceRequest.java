package com.project.delivery.notification.api.dto.request;

import com.project.delivery.core.constant.NotificationDevicePlatform;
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