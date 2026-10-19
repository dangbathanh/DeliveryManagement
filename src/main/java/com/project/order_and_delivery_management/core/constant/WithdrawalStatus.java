package com.project.order_and_delivery_management.core.constant;

public enum WithdrawalStatus {
    RESERVED,
    SUBMISSION_UNKNOWN,
    PROCESSING,
    SUCCEEDED,
    FAILED;

    public boolean isOpen() {
        return this == RESERVED
                || this == SUBMISSION_UNKNOWN
                || this == PROCESSING;
    }

    public boolean isTerminal() {
        return this == SUCCEEDED || this == FAILED;
    }
}