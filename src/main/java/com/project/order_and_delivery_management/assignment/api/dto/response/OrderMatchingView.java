package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.OrderMatchingDisplayState;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperPublicSummary;

public record OrderMatchingView(
        Long orderId,
        OrderMatchingDisplayState state,
        Long assignmentId,
        ShipperPublicSummary shipper
) {
}