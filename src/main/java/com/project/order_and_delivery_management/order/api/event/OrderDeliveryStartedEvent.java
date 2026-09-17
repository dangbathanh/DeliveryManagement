package com.project.order_and_delivery_management.order.api.event;

import java.time.Instant;

public record OrderDeliveryStartedEvent(
        Long orderId,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        Instant occurredAt
) {
}