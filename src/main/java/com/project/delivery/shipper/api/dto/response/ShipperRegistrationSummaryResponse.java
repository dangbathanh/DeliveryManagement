package com.project.delivery.shipper.api.dto.response;

import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;

import java.time.Instant;

public record ShipperRegistrationSummaryResponse(
        Long registrationId,
        Long shipperId,
        String fullName,
        String phoneNumber,
        String vehicleType,
        String licensePlate,
        ShipperRegistrationStatus status,
        Instant submittedAt
) {
}
