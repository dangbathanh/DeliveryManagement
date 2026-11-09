package com.project.delivery.payment.internal.repository;

public interface PaymentAttemptRoutingProjection {

    Long getOrderId();

    Long getPaymentId();

    Long getWalletTopUpId();

    Long getAttemptId();
}