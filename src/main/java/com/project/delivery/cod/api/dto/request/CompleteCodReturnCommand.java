package com.project.delivery.cod.api.dto.request;

import java.time.Instant;

public record CompleteCodReturnCommand(
        Long orderId,
        Long assignmentId,
        Long shipperId,
        Instant completedAt
) {
}
