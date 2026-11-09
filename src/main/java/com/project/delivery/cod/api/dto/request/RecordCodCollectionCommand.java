package com.project.delivery.cod.api.dto.request;

import java.time.Instant;

public record RecordCodCollectionCommand(
        Long orderId,
        Long assignmentId,
        Long shipperId,
        Instant collectedAt
) {
}