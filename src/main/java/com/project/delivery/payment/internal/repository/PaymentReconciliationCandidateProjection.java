package com.project.delivery.payment.internal.repository;

import java.time.Instant;

public interface PaymentReconciliationCandidateProjection {

    Long getAttemptId();

    Instant getExpiresAt();
}