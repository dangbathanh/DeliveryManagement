package com.project.order_and_delivery_management.assignment.api.event;

import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentUpdateType;

import java.time.Instant;

public record DeliveryAssignmentUpdatedEvent(
        Long assignmentId,
        Long orderId,
        Long shipperId,
        DeliveryAssignmentUpdateType updateType,
        Instant occurredAt
) {
}