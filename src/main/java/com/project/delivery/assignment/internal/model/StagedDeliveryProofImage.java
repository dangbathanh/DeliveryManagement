package com.project.delivery.assignment.internal.model;

public record StagedDeliveryProofImage(
        int sequence,
        String tempObjectKey,
        String finalObjectKey,
        String contentType,
        long sizeBytes
) {
}