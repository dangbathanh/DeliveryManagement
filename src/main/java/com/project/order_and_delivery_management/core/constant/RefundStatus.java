package com.project.order_and_delivery_management.core.constant;

public enum RefundStatus {
    PENDING,
    PROCESSING,
    SUCCEEDED,
    MANUAL_REVIEW;

    public boolean isOpen() {
        return this == PENDING || this == PROCESSING;
    }

    public boolean isTerminal() {
        return this == SUCCEEDED
                || this == MANUAL_REVIEW;
    }
}