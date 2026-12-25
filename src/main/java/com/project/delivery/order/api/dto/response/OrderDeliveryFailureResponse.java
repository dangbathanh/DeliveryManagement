package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.DeliveryFailureReason;

import java.time.Instant;

public record OrderDeliveryFailureResponse(
        DeliveryFailureReason reason,
        String note,
        Instant returnStartedAt,
        Instant returnedAt
) {
}
