package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.OrderMatchingDisplayState;
import com.project.delivery.shipper.api.dto.response.ShipperPublicSummary;

public record OrderMatchingView(
        Long orderId,
        OrderMatchingDisplayState state,
        Long assignmentId,
        ShipperPublicSummary shipper
) {
}