package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.OrderCancelledBy;

import java.time.Instant;

public record OrderCancellationResponse(
        Instant cancelledAt,
        OrderCancelledBy cancelledBy,
        String reason
) {
}
