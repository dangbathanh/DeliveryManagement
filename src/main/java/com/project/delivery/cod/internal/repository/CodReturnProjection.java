package com.project.delivery.cod.internal.repository;

import com.project.delivery.core.constant.CodReceivableStatus;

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