package com.project.delivery.payment.api.dto.response;

import com.project.delivery.core.constant.RefundStatus;

import java.time.Instant;

public record ShippingFeeRefundSummaryResponse(
        RefundStatus status,
        Long amount,
        Instant requestedAt,
        Instant processingAt,
        Instant completedAt,
        Instant manualReviewAt
) {
}