package com.project.order_and_delivery_management.user.api.dto.response;

import java.time.Instant;

public record ShipperAvailabilitySessionResponse(
        Long sessionId,
        Instant startedAt,
        Instant endedAt,
        Long durationSeconds
) {
}