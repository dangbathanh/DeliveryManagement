package com.project.delivery.cod.api.dto.response;

import com.project.delivery.core.constant.CodReceivableStatus;
import java.time.Instant;

public record CodReturnSnapshot(
        Long returnReceivableId,
        Long returnCollectionId,
        Long orderId,
        Long assignmentId,
        Long shipperId,
        Long senderCustomerId,
        Long advanceId,
        long advanceRecoveryAmount,
        long outboundShippingFeeAmount,
        long returnFeeAmount,
        long totalAmount,
        String currency,
        Instant startedAt,
        Instant completedAt,
        Instant collectedAt,
        CodReceivableStatus receivableStatus
) {
}
