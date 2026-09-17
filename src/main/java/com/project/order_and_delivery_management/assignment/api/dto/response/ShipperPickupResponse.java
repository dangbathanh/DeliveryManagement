package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.OrderStatus;

import java.time.Instant;
import java.util.List;

public record ShipperPickupResponse(
        Long assignmentId,
        Long orderId,
        OrderStatus orderStatus,
        Instant pickedUpAt,
        Long advanceId,
        long advancedAmount,
        String currency,
        List<Long> proofIds,
        Long senderCollectionId,
        long senderCollectionAmount,
        Instant senderCollectedAt
) {
}