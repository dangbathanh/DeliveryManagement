package com.project.delivery.order.internal.repository;

import java.time.Instant;

public interface OnlinePaymentExpiryCandidateProjection {

    Long getOrderId();

    Instant getPaymentDueAt();
}