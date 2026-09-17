package com.project.order_and_delivery_management.assignment.internal.repository;

import java.time.Instant;

public interface OrderMatchingDueCandidateProjection {

    Long getMatchingId();

    Instant getNextAttemptAt();
}