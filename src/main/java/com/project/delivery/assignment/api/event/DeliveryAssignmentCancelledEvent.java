package com.project.delivery.assignment.api.event;

import com.project.delivery.core.constant.DeliveryAssignmentCancelledBy;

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