package com.project.delivery.order.api.event;

import java.time.Instant;

public record OrderPickedUpEvent(
        Long orderId,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        Instant occurredAt
) {
}