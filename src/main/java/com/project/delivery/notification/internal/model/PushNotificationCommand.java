package com.project.delivery.notification.internal.model;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.NotificationCategory;
import com.project.delivery.core.constant.PushNotificationType;

import java.util.Map;

public record PushNotificationCommand(
        NotificationCategory category,
        PushNotificationType type,
        String title,
        String body,
        Map<String, String> data
) {
    public PushNotificationCommand {
        if (category == null
                || type == null
                || title == null
                || title.isBlank()
                || title.length()
                > BaseConstant.NOTIFICATION_TITLE_MAX_LENGTH
                || body == null
                || body.isBlank()
                || body.length()
                > BaseConstant.NOTIFICATION_BODY_MAX_LENGTH
                || data == null) {
            throw new IllegalArgumentException(
                    "Push notification content is invalid"
            );
        }

        if (data.entrySet().stream().anyMatch(entry ->
                entry.getKey() == null
                        || entry.getKey().isBlank()
                        || entry.getValue() == null)) {
            throw new IllegalArgumentException(
                    "Push notification data is invalid"
            );
        }

        data = Map.copyOf(data);
    }
}