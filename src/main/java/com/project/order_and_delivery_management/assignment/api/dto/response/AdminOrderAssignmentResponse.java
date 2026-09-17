package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentCancelledBy;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperPublicSummary;

import java.time.Instant;

public record AdminOrderAssignmentResponse(
        Long assignmentId,
        Long offerId,
        ShipperPublicSummary shipper,
        DeliveryAssignmentStatus status,
        Instant assignedAt,
        Instant pickedUpAt,
        Instant deliveryStartedAt,
        Instant returnStartedAt,
        Instant endedAt,
        DeliveryAssignmentCancelledBy cancelledBy,
        String cancellationReason
) {
}