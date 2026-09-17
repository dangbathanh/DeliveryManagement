package com.project.order_and_delivery_management.order.api.dto.response;

import com.project.order_and_delivery_management.core.constant.OrderOutcomeType;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.constant.OrderVerificationStatus;

import java.time.Instant;

public record OrderOutcomeVerificationResponse(
        Long orderId,
        OrderStatus orderStatus,
        OrderOutcomeType outcomeType,
        OrderVerificationStatus verificationStatus,
        Instant verifiedAt
) {
}