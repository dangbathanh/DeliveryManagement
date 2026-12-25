package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.OrderMatchingDisplayState;

public record CustomerOrderMatchingResponse(
        OrderMatchingDisplayState state,
        CustomerOrderShipperResponse shipper
) {
}
