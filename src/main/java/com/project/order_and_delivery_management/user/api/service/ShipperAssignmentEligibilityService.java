package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.user.api.dto.response.ShipperAssignmentEligibilitySnapshot;

public interface ShipperAssignmentEligibilityService {

    ShipperAssignmentEligibilitySnapshot lockForAssignment(
            Long shipperId
    );
}