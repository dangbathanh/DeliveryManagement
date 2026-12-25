package com.project.delivery.shipper.api.dto.response;

import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;

public record ShipperAssignmentEligibilitySnapshot(
        Long shipperId,
        ShipperAccessStatus accessStatus,
        ShipperOnboardingStatus onboardingStatus,
        ShipperOnlineStatus onlineStatus,
        long codAdvanceLimit
) {

    public boolean eligibleForNewAssignment() {
        return accessStatus == ShipperAccessStatus.ACTIVE
                && onboardingStatus == ShipperOnboardingStatus.APPROVED
                && onlineStatus == ShipperOnlineStatus.ONLINE;
    }

    public boolean canAdvance(long amount) {
        return amount <= codAdvanceLimit;
    }
}
