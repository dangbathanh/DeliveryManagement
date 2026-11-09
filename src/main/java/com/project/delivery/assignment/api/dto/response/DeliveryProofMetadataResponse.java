package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.DeliveryProofType;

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