package com.project.order_and_delivery_management.payment.internal.model;

public enum PaymentReconciliationAction {
    KEEP_OPEN,
    SUCCEED,
    FAIL,
    EXPIRE,
    CANCEL
}