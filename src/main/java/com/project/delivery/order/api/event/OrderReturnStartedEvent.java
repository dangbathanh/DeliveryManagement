package com.project.delivery.order.api.event;

import java.time.Instant;

public record OrderReturnStartedEvent(
        Long orderId,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        Instant occurredAt
) {
}