package com.project.delivery.payment.api.dto.response;

import com.project.delivery.core.constant.PaymentStatus;

import java.time.Instant;

public record ShippingFeePaymentResponse(
        PaymentStatus status,
        Long amount,
        Instant paymentDueAt,
        Instant paidAt,
        PaymentAttemptSummaryResponse latestAttempt,
        ShippingFeeRefundSummaryResponse refund
) {
}