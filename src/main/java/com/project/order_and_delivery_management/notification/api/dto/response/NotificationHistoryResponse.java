package com.project.order_and_delivery_management.notification.api.dto.response;

import com.project.order_and_delivery_management.core.constant.NotificationCategory;
import com.project.order_and_delivery_management.core.constant.PushNotificationType;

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