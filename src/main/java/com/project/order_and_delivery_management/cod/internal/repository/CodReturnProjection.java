package com.project.order_and_delivery_management.cod.internal.repository;

import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;

import java.time.Instant;

public interface CodReturnProjection {

    Long getReturnReceivableId();

    Long getReturnCollectionId();

    Long getOrderId();

    Long getAssignmentId();

    Long getShipperId();

    Long getSenderCustomerId();

    Long getAdvanceId();

    long getAdvanceRecoveryAmount();

    long getOutboundShippingFeeAmount();

    long getReturnFeeAmount();

    long getTotalAmount();

    String getCurrency();

    Instant getStartedAt();

    Instant getCompletedAt();

    Instant getCollectedAt();

    CodReceivableStatus getReceivableStatus();
}