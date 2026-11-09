package com.project.delivery.notification.api.dto.response;

import com.project.delivery.core.constant.NotificationCategory;
import com.project.delivery.core.constant.PushNotificationType;

import java.time.Instant;
import java.util.Map;

public record NotificationHistoryResponse(
        Long notificationId,
        NotificationCategory category,
        PushNotificationType type,
        String title,
        String body,
        Map<String, String> data,
        Instant occurredAt
) {
    public NotificationHistoryResponse {
        data = Map.copyOf(data);
    }
}