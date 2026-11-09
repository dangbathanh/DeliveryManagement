package com.project.delivery.settlement.api.dto.request;

import com.project.delivery.core.constant.OrderOutcomeType;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;

import java.time.Instant;

public record SettleAssignmentCommand(
        Long assignmentId,
        Long orderId,
        Long shipperId,
        OrderOutcomeType outcome,
        ShippingFeePayer shippingFeePayer,
        ShippingFeePaymentMethod shippingFeePaymentMethod,
        Long grossShippingFee,
        Long shippingDiscountAmount,
        Long payableShippingFee,
        Long returnFeeAmount,
        ShippingFeePayer returnFeePayer,
        String currency,
        Instant settledAt
) {
}