package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.OrderOutcomeType;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.constant.OrderVerificationStatus;

import java.time.Instant;

public record OrderOutcomeVerificationResponse(
        Long orderId,
        OrderStatus orderStatus,
        OrderOutcomeType outcomeType,
        OrderVerificationStatus verificationStatus,
        Instant verifiedAt
) {
}