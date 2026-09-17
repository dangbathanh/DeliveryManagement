package com.project.order_and_delivery_management.cod.api.dto.request;

public record CodAssignmentCashFlowQuery(
        Long orderId,
        Long assignmentId,
        Long shipperId
) {
}