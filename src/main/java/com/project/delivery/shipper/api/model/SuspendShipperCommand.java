package com.project.delivery.shipper.api.model;

import java.time.Instant;

public record SuspendShipperCommand(
        Long shipperId,
        Long adminId,
        String reason,
        Instant suspendedUntil
) {
}