package com.project.order_and_delivery_management.payout.internal.model;

public enum MockRefundLookupOutcome {
    NOT_FOUND,
    PROCESSING,
    SUCCEEDED,
    REJECTED,
    TIMEOUT
}