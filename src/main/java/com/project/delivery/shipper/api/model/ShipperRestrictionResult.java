package com.project.delivery.shipper.api.model;

import java.time.Instant;

public record ShipperRestrictionResult(
        Long shipperId,
        ShipperAccessStatus accessStatus,
        Instant restrictedAt,
        Instant suspendedUntil,
        Long restrictedByAdminId,
        String restrictionReason
) {
}
