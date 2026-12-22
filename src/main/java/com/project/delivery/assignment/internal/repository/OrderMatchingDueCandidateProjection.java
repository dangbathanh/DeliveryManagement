package com.project.delivery.assignment.internal.repository;

import java.time.Instant;

public interface OrderMatchingDueCandidateProjection {

    Long getMatchingId();

    Long getOrderId();

    Instant getNextAttemptAt();
}