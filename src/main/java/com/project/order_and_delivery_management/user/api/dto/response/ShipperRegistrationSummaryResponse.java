package com.project.order_and_delivery_management.user.api.dto.response;

import com.project.order_and_delivery_management.core.constant.ShipperRegistrationStatus;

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
