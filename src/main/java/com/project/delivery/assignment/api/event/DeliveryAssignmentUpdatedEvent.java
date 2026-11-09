package com.project.delivery.assignment.api.event;

import com.project.delivery.core.constant.DeliveryAssignmentUpdateType;

import java.time.Instant;

public record DeliveryAssignmentUpdatedEvent(
        Long assignmentId,
        Long orderId,
        Long shipperId,
        DeliveryAssignmentUpdateType updateType,
        Instant occurredAt
) {
}