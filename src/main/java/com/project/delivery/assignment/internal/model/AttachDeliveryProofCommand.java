package com.project.delivery.assignment.internal.model;

import com.project.delivery.core.constant.DeliveryProofType;

import java.time.Instant;
import java.util.List;

public record AttachDeliveryProofCommand(
        Long orderId,
        Long assignmentId,
        Long shipperId,
        DeliveryProofType proofType,
        Instant recordedAt,
        List<StagedDeliveryProofImage> images
) {
}