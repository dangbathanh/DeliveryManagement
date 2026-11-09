package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.CodReceivableStatus;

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