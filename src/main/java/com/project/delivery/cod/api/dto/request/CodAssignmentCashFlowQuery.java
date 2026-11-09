package com.project.delivery.cod.api.dto.request;

public record CodAssignmentCashFlowQuery(
        Long orderId,
        Long assignmentId,
        Long shipperId
) {
}