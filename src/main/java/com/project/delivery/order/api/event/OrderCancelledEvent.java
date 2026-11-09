package com.project.delivery.order.api.event;

import com.project.delivery.core.constant.OrderCancelledBy;

import java.time.Instant;

public record OrderCancelledEvent(
        Long orderId,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        OrderCancelledBy cancelledBy,
        Instant occurredAt
) {
}