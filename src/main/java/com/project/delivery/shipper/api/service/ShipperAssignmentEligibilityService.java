package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.dto.response.ShipperAssignmentEligibilitySnapshot;

public interface ShipperAssignmentEligibilityService {

    ShipperAssignmentEligibilitySnapshot lockForAssignment(
            Long shipperId
    );
}