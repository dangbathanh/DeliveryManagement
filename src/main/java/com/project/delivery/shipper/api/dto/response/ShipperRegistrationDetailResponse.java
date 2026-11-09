package com.project.delivery.shipper.api.dto.response;

import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;

import java.time.Instant;

public record ShipperRegistrationDetailResponse(
        Long registrationId,
        Long shipperId,
        String fullName,
        String phoneNumber,
        String email,
        String vehicleType,
        String licensePlate,
        String driverLicenseNumber,
        ShipperRegistrationStatus status,
        ShipperAccessStatus accessStatus,
        ShipperOnboardingStatus onboardingStatus,
        String rejectionReason,
        Instant submittedAt,
        String identityImageFrontUrl,
        String identityImageBackUrl,
        String driverLicenseFrontUrl,
        String vehicleRegistrationUrl
) {
}
