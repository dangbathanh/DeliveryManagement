package com.project.order_and_delivery_management.payment.internal.repository;

import java.time.Instant;

public interface PaymentReconciliationCandidateProjection {

    Long getAttemptId();

    Instant getExpiresAt();
}