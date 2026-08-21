package com.project.order_and_delivery_management.user.api.dto.response;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.ShipperRegistrationStatus;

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
        AccountStatus accountStatus,
        String rejectionReason,
        Instant submittedAt,
        String identityImageFrontUrl,
        String identityImageBackUrl,
        String driverLicenseFrontUrl,
        String vehicleRegistrationUrl
) {
}
