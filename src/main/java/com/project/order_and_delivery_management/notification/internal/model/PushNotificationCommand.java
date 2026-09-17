package com.project.order_and_delivery_management.notification.internal.model;

import java.util.Map;

public record PushNotificationCommand(
        String title,
        String body,
        Map<String, String> data
) {
    public PushNotificationCommand {
        if (title == null || title.isBlank()
                || body == null || body.isBlank()
                || data == null) {
            throw new IllegalArgumentException(
                    "Push notification content is invalid"
            );
        }

        data = Map.copyOf(data);
    }
}