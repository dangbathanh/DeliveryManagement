package com.project.delivery.assignment.internal.model;

public enum MatchingResult {
    SKIPPED,
    WAITING,
    RETRY_SCHEDULED,
    EXHAUSTED,
    CANDIDATE_UNAVAILABLE,
    OFFER_CREATED
}