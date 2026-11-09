package com.project.delivery.assignment.api.dto.response;

public record DeliveryTrackingAssignmentContext(
        Long assignmentId,
        Long orderId,
        Long shipperId
) {
}