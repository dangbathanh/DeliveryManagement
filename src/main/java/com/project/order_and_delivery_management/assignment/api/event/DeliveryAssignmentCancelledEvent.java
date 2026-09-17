package com.project.order_and_delivery_management.assignment.api.event;

import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentCancelledBy;

import java.time.Instant;

public record DeliveryAssignmentCancelledEvent(
        Long assignmentId,
        Long orderId,
        String orderCode,
        Long shipperId,
        Long customerId,
        Long receiverCustomerId,
        DeliveryAssignmentCancelledBy cancelledBy,
        Instant occurredAt
) {
}