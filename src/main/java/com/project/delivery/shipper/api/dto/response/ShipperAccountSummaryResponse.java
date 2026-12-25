package com.project.delivery.shipper.api.dto.response;

import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;

import java.time.Instant;

public record ShipperAccountSummaryResponse(
        Long id,
        String fullName,
        String phoneNumber,
        String email,
        String licensePlate,
        ShipperAccessStatus accountStatus,
        ShipperOnboardingStatus onboardingStatus,
        ShipperOnlineStatus onlineStatus,
        Instant suspendedUntil,
        String restrictionReason,
        Instant createdAt
) {
}
