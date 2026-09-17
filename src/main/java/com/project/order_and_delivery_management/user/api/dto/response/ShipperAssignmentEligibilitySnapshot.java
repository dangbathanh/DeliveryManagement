package com.project.order_and_delivery_management.user.api.dto.response;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.ShipperOnlineStatus;

public record ShipperAssignmentEligibilitySnapshot(
        Long shipperId,
        AccountStatus accountStatus,
        ShipperOnlineStatus onlineStatus
) {

    public boolean eligibleForNewAssignment() {
        return accountStatus == AccountStatus.ACTIVE
                && onlineStatus == ShipperOnlineStatus.ONLINE;
    }
}