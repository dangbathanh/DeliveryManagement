package com.project.delivery.outbox.internal.entity;

import com.project.delivery.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.util.UUID;

@Entity
@Table(name = "outbox_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OutboxEvent extends BaseEntity {

    @Column(name = "event_id", nullable = false, updatable = false, length = 36)
    String eventId;

    @Column(nullable = false, updatable = false, length = 100)
    String topic;

    @Column(name = "message_key", nullable = false, updatable = false, length = 100)
    String messageKey;

    @Column(name = "event_type", nullable = false, updatable = false, length = 100)
    String eventType;

    @Column(nullable = false, updatable = false, columnDefinition = "text")
    String payload;

    @Column(name = "correlation_id", updatable = false, length = 128)
    String correlationId;

    public static OutboxEvent create(
            String topic,
            String messageKey,
            String eventType,
            String payload,
            String correlationId
    ) {
        OutboxEvent event = new OutboxEvent();
        event.eventId = UUID.randomUUID().toString();
        event.topic = requireText(topic, "topic");
        event.messageKey = requireText(messageKey, "messageKey");
        event.eventType = requireText(eventType, "eventType");
        event.payload = requireText(payload, "payload");
        event.correlationId = correlationId;
        return event;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Outbox " + field + " must not be blank");
        }
        return value;
    }
}
