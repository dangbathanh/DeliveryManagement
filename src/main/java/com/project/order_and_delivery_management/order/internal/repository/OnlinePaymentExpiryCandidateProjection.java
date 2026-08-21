package com.project.order_and_delivery_management.order.internal.repository;

import java.time.Instant;

public interface OnlinePaymentExpiryCandidateProjection {

    Long getOrderId();

    Instant getPaymentDueAt();
}