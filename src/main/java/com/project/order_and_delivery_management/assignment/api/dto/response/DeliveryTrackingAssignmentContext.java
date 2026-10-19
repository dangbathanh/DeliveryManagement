package com.project.order_and_delivery_management.assignment.api.dto.response;

public record DeliveryTrackingAssignmentContext(
        Long assignmentId,
        Long orderId,
        Long shipperId
) {
}