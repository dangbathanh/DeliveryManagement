package com.project.order_and_delivery_management.realtime.internal.service;

import com.project.order_and_delivery_management.core.constant.RealtimeEventType;
import com.project.order_and_delivery_management.core.constant.RealtimeResourceType;
import com.project.order_and_delivery_management.realtime.api.dto.response.RealtimeUpdateResponse;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class RealtimeMessageFactory {

    public RealtimeUpdateResponse order(
            RealtimeEventType eventType,
            Long orderId,
            Instant occurredAt
    ) {
        return create(
                RealtimeResourceType.ORDER,
                eventType,
                orderId,
                null,
                null,
                null,
                occurredAt
        );
    }

    public RealtimeUpdateResponse matching(
            RealtimeEventType eventType,
            Long orderId,
            Long matchingId,
            Instant occurredAt
    ) {
        return create(
                RealtimeResourceType.MATCHING,
                eventType,
                orderId,
                null,
                null,
                matchingId,
                occurredAt
        );
    }

    public RealtimeUpdateResponse offer(
            RealtimeEventType eventType,
            Long orderId,
            Long offerId,
            Instant occurredAt
    ) {
        return create(
                RealtimeResourceType.OFFER,
                eventType,
                orderId,
                null,
                offerId,
                null,
                occurredAt
        );
    }

    public RealtimeUpdateResponse assignment(
            RealtimeEventType eventType,
            Long orderId,
            Long assignmentId,
            Instant occurredAt
    ) {
        return create(
                RealtimeResourceType.ASSIGNMENT,
                eventType,
                orderId,
                assignmentId,
                null,
                null,
                occurredAt
        );
    }

    private RealtimeUpdateResponse create(
            RealtimeResourceType resourceType,
            RealtimeEventType eventType,
            Long orderId,
            Long assignmentId,
            Long offerId,
            Long matchingId,
            Instant occurredAt
    ) {
        if (resourceType == null
                || eventType == null
                || occurredAt == null) {
            throw new IllegalArgumentException(
                    "Realtime message metadata is required"
            );
        }

        return new RealtimeUpdateResponse(
                UUID.randomUUID(),
                resourceType,
                eventType,
                orderId,
                assignmentId,
                offerId,
                matchingId,
                occurredAt
        );
    }
}