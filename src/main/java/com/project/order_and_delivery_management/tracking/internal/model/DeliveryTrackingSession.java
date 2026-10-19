package com.project.order_and_delivery_management.tracking.internal.model;

public record DeliveryTrackingSession(
        Long assignmentId,
        Long orderId,
        Long shipperId,
        Long customerId,
        Long receiverCustomerId
) {
}