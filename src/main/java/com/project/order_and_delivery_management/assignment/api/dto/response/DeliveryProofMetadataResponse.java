package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.DeliveryProofType;

import java.time.Instant;

public record DeliveryProofMetadataResponse(
        Long proofId,
        DeliveryProofType proofType,
        int sequence,
        String contentType,
        long sizeBytes,
        Instant recordedAt
) {
}