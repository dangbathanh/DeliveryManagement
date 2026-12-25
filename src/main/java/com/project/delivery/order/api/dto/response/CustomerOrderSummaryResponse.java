package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.OrderMatchingDisplayState;
import com.project.delivery.core.constant.OrderStatus;

import java.time.Instant;

public record CustomerOrderSummaryResponse(
        Long id,
        String orderCode,
        OrderStatus status,
        OrderMatchingDisplayState matchingState,

        String senderName,
        String senderPhone,
        String pickupAddress,

        String receiverName,
        String receiverPhone,
        String deliveryAddress,

        Long goodsCollectionAmount,
        Long grossShippingFee,
        Long payableShippingFee,

        Instant createdAt
) {
}
