package com.project.order_and_delivery_management.assignment.internal.model;

import com.project.order_and_delivery_management.core.constant.DeliveryProofType;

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