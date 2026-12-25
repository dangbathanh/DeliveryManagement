package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.OrderMatchingDisplayState;
import com.project.delivery.core.constant.OrderStatus;

import java.time.Instant;

public record AdminOrderSummaryResponse(
        Long id,
        String orderCode,
        OrderStatus status,
        String senderName,
        String receiverName,
        Long payableShippingFee,
        OrderMatchingDisplayState matchingState,
        AssignedShipper shipper,
        Instant createdAt
) {

    public record AssignedShipper(
            Long id,
            String fullName
    ) {
    }
}
