package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;

import java.time.Instant;

public record ShipperReceiverCollectionResponse(
        Long assignmentId,
        Long orderId,
        Long receiverCollectionId,
        long receiverCollectionAmount,
        String currency,
        Instant receiverCollectedAt,
        CodReceivableStatus receivableStatus
) {
}