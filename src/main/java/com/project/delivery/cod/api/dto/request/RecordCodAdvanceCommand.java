package com.project.delivery.cod.api.dto.request;

import java.time.Instant;

public record RecordCodAdvanceCommand(
        Long orderId,
        Long assignmentId,
        Long shipperId,
        Instant advancedAt
) {
}