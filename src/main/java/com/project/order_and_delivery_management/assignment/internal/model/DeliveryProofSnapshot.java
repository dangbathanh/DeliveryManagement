package com.project.order_and_delivery_management.assignment.internal.model;

import com.project.order_and_delivery_management.core.constant.DeliveryProofType;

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