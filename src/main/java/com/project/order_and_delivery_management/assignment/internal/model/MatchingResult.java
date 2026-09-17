package com.project.order_and_delivery_management.assignment.internal.model;

public enum MatchingResult {
    SKIPPED,
    WAITING,
    RETRY_SCHEDULED,
    EXHAUSTED,
    CANDIDATE_UNAVAILABLE,
    OFFER_CREATED
}