package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.OrderMatchingDisplayState;
import com.project.delivery.shipper.api.dto.response.ShipperPublicSummary;

public record AdminOrderMatchingResponse(
        OrderMatchingDisplayState state,
        ShipperPublicSummary shipper
) {
}
