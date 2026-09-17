package com.project.order_and_delivery_management.order.api.event;

import java.time.Instant;

public record OrderDeliveredEvent(
        Long orderId,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        Instant occurredAt
) {
}