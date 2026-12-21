package com.project.delivery.order.api.event;

import java.time.Instant;

public record OrderOpenedForAssignmentEvent(
        Long orderId,
        Instant occurredAt
) {

    public static final String EVENT_TYPE = "OrderOpenedForAssignmentEvent";
}
