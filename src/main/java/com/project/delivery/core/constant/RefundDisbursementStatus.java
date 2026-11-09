package com.project.delivery.core.constant;

public enum RefundDisbursementStatus {
    RESERVED,
    SUBMISSION_UNKNOWN,
    PROCESSING,
    SUCCEEDED,
    MANUAL_REVIEW;

    public boolean isOpen() {
        return this == RESERVED
                || this == SUBMISSION_UNKNOWN
                || this == PROCESSING;
    }

    public boolean isTerminal() {
        return this == SUCCEEDED
                || this == MANUAL_REVIEW;
    }
}