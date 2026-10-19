package com.project.order_and_delivery_management.notification.internal.entity;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.NotificationCategory;
import com.project.order_and_delivery_management.core.constant.PushNotificationType;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "recipient_notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class RecipientNotification extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(
            name = "auth_domain",
            nullable = false,
            length = 30
    )
    AuthDomain authDomain;

    @Column(name = "subject_id", nullable = false)
    Long subjectId;

    @Enumerated(EnumType.STRING)
    @Column(
            nullable = false,
            length = 30
    )
    NotificationCategory category;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "notification_type",
            nullable = false,
            length = 60
    )
    PushNotificationType type;

    @Column(
            nullable = false,
            length = BaseConstant.NOTIFICATION_TITLE_MAX_LENGTH
    )
    String title;

    @Column(
            nullable = false,
            length = BaseConstant.NOTIFICATION_BODY_MAX_LENGTH
    )
    String body;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "notification_data",
            nullable = false,
            columnDefinition = "json"
    )
    Map<String, String> data;

    @Column(name = "occurred_at", nullable = false)
    Instant occurredAt;

    public static RecipientNotification create(
            AuthDomain authDomain,
            Long subjectId,
            NotificationCategory category,
            PushNotificationType type,
            String title,
            String body,
            Map<String, String> data,
            Instant occurredAt
    ) {
        requireRecipient(authDomain, subjectId);
        requireContent(
                category,
                type,
                title,
                body,
                data,
                occurredAt
        );

        RecipientNotification notification =
                new RecipientNotification();

        notification.authDomain = authDomain;
        notification.subjectId = subjectId;
        notification.category = category;
        notification.type = type;
        notification.title = title.trim();
        notification.body = body.trim();
        notification.data = Map.copyOf(data);
        notification.occurredAt = occurredAt;

        return notification;
    }

    private static void requireRecipient(
            AuthDomain authDomain,
            Long subjectId
    ) {
        boolean supportedDomain =
                authDomain == AuthDomain.CUSTOMER
                        || authDomain == AuthDomain.SHIPPER;

        if (!supportedDomain
                || subjectId == null
                || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Notification recipient is invalid"
            );
        }
    }

    private static void requireContent(
            NotificationCategory category,
            PushNotificationType type,
            String title,
            String body,
            Map<String, String> data,
            Instant occurredAt
    ) {
        if (category == null
                || type == null
                || occurredAt == null
                || data == null) {
            throw new IllegalArgumentException(
                    "Notification content is incomplete"
            );
        }

        if (title == null
                || title.isBlank()
                || title.length()
                > BaseConstant.NOTIFICATION_TITLE_MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Notification title is invalid"
            );
        }

        if (body == null
                || body.isBlank()
                || body.length()
                > BaseConstant.NOTIFICATION_BODY_MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Notification body is invalid"
            );
        }

        if (data.entrySet().stream().anyMatch(entry ->
                entry.getKey() == null
                        || entry.getKey().isBlank()
                        || entry.getValue() == null)) {
            throw new IllegalArgumentException(
                    "Notification data is invalid"
            );
        }
    }

}