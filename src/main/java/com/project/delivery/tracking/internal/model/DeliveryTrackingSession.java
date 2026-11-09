package com.project.delivery.tracking.internal.model;

public record DeliveryTrackingSession(
        Long assignmentId,
        Long orderId,
        Long shipperId,
        Long customerId,
        Long receiverCustomerId
) {
}