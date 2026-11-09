package com.project.delivery.assignment.internal.model;

import com.project.delivery.core.constant.DeliveryProofType;

import java.time.Instant;

public record DeliveryProofSnapshot(
        Long proofId,
        Long orderId,
        Long assignmentId,
        Long shipperId,
        DeliveryProofType proofType,
        int sequence,
        String contentType,
        long sizeBytes,
        Instant recordedAt
) {
}