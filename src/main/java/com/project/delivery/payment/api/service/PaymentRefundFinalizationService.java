package com.project.delivery.payment.api.service;

import java.time.Instant;

public interface PaymentRefundFinalizationService {

    void markProcessing(
            Long refundId,
            Instant occurredAt
    );

    void markSucceeded(
            Long refundId,
            Instant occurredAt
    );

    void markManualReview(
            Long refundId,
            String reason,
            Instant occurredAt
    );
}