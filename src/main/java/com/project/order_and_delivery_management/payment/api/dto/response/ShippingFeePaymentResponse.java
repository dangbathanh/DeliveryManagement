package com.project.order_and_delivery_management.payment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.PaymentStatus;

import java.time.Instant;

public record ShippingFeePaymentResponse(
        Long orderId,
        String orderCode,
        Long paymentId,
        PaymentStatus paymentStatus,
        Long shippingFeeAmount,
        String currency,
        Instant paymentDueAt,
        Instant paidAt,
        PaymentAttemptSummaryResponse latestAttempt,
        ShippingFeeRefundSummaryResponse refund
) {
}