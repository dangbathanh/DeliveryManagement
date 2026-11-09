package com.project.delivery.shipper.api.dto.response;

import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;

import java.time.Instant;

public record ShipperRegistrationReviewResponse(
        Long registrationId,
        ShipperRegistrationStatus registrationStatus,
        ShipperAccessStatus accessStatus,
        ShipperOnboardingStatus onboardingStatus,
        String rejectionReason,
        Instant reviewedAt
) {
}
