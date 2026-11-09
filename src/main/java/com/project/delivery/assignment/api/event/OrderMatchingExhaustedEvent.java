package com.project.delivery.assignment.api.event;

import java.time.Instant;

public record OrderMatchingExhaustedEvent(
        Long matchingId,
        Long orderId,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        Instant occurredAt
) {
}