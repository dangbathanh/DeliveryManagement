package com.project.delivery.cod.api.dto.response;

import com.project.delivery.core.constant.CodCollectionPayer;
import com.project.delivery.core.constant.CodReceivableStatus;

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