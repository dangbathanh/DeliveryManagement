package com.project.delivery.realtime.api.dto.response;

import com.project.delivery.core.constant.RealtimeEventType;
import com.project.delivery.core.constant.RealtimeResourceType;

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