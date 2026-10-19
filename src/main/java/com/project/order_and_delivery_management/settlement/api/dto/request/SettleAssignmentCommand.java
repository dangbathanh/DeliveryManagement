package com.project.order_and_delivery_management.settlement.api.dto.request;

import com.project.order_and_delivery_management.core.constant.OrderOutcomeType;
import com.project.order_and_delivery_management.core.constant.ShippingFeePayer;
import com.project.order_and_delivery_management.core.constant.ShippingFeePaymentMethod;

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