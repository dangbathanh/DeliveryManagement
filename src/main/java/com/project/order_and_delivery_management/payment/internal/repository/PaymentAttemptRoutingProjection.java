package com.project.order_and_delivery_management.payment.internal.repository;

public interface PaymentAttemptRoutingProjection {

    Long getOrderId();

    Long getPaymentId();

    Long getWalletTopUpId();

    Long getAttemptId();
}