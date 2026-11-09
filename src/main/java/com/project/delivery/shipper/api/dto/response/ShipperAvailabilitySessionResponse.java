package com.project.delivery.shipper.api.dto.response;

import java.time.Instant;

public record ShipperAvailabilitySessionResponse(
        Long sessionId,
        Instant startedAt,
        Instant endedAt,
        Long durationSeconds
) {
}