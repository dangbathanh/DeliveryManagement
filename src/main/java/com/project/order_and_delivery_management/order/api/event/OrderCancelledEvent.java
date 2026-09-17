package com.project.order_and_delivery_management.order.api.event;

import com.project.order_and_delivery_management.core.constant.OrderCancelledBy;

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