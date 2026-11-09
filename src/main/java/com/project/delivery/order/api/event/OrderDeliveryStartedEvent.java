package com.project.delivery.order.api.event;

import java.time.Instant;

public record OrderDeliveryStartedEvent(
        Long orderId,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        Instant occurredAt
) {
}