package com.project.order_and_delivery_management.realtime.api.dto.response;

import com.project.order_and_delivery_management.core.constant.RealtimeEventType;
import com.project.order_and_delivery_management.core.constant.RealtimeResourceType;

import java.time.Instant;
import java.util.UUID;

public record RealtimeUpdateResponse(
        UUID messageId,
        RealtimeResourceType resourceType,
        RealtimeEventType eventType,
        Long orderId,
        Long assignmentId,
        Long offerId,
        Long matchingId,
        Instant occurredAt
) {
}