package com.project.order_and_delivery_management.assignment.internal.model;

public record StagedDeliveryProofImage(
        int sequence,
        String tempObjectKey,
        String finalObjectKey,
        String contentType,
        long sizeBytes
) {
}