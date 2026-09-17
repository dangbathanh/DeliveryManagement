package com.project.order_and_delivery_management.cod.api.dto.request;

import java.time.Instant;

public record RecordCodCollectionCommand(
        Long orderId,
        Long assignmentId,
        Long shipperId,
        Instant collectedAt
) {
}