package com.project.order_and_delivery_management.cod.api.dto.response;

import com.project.order_and_delivery_management.core.constant.CodCollectionPayer;
import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;

import java.time.Instant;

public record CodCollectionSnapshot(
        Long collectionId,
        Long orderId,
        Long assignmentId,
        Long shipperId,
        CodCollectionPayer payer,
        Long amount,
        String currency,
        Instant collectedAt,
        CodReceivableStatus receivableStatus
) {
}