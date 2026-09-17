package com.project.order_and_delivery_management.assignment.api.event;

import java.time.Instant;

public record OrderMatchingRetriedEvent(
        Long matchingId,
        Long orderId,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        Instant occurredAt
) {
}