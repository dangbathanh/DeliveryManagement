package com.project.order_and_delivery_management.user.api.dto.response;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.ShipperRegistrationStatus;

import java.time.Instant;

public record ShipperRegistrationReviewResponse(
        Long registrationId,
        ShipperRegistrationStatus registrationStatus,
        AccountStatus accountStatus,
        String rejectionReason,
        Instant reviewedAt
) {
}