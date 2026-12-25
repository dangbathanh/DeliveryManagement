package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.GoodsType;

import java.time.Instant;

public record ShipperAssignmentHistorySummaryResponse(
        Long assignmentId,
        DeliveryAssignmentStatus status,
        Instant assignedAt,
        Instant endedAt,
        HistoryOrder order
) {

    public record HistoryOrder(
            String orderCode,
            GoodsType goodsType,
            String goodsDescription,
            long distanceMeters,
            Long payableShippingFee
    ) {
    }
}
