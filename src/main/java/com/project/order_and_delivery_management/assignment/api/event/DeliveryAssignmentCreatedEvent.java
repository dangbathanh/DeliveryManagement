package com.project.order_and_delivery_management.assignment.api.event;

import java.time.Instant;

public record DeliveryAssignmentCreatedEvent(
        Long assignmentId,
        Long offerId,
        Long orderId,
        String orderCode,
        Long shipperId,
        Instant occurredAt
) {
}