package com.project.delivery.core.constant;

public enum AssignmentCashEntryType {
    ADVANCE_TO_SENDER(true),
    SENDER_FEE(false),
    RECEIVER_PAYMENT(false),
    RETURN_FROM_SENDER(false);

    private final boolean cashOut;

    AssignmentCashEntryType(boolean cashOut) {
        this.cashOut = cashOut;
    }

    public boolean isCashOut() {
        return cashOut;
    }
}
