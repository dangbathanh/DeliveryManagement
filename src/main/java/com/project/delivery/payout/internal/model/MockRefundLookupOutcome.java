package com.project.delivery.payout.internal.model;

public enum MockRefundLookupOutcome {
    NOT_FOUND,
    PROCESSING,
    SUCCEEDED,
    REJECTED,
    TIMEOUT
}