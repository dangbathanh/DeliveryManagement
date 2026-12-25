package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.DeliveryAssignmentCancelledBy;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.shipper.api.dto.response.ShipperPublicSummary;

import java.time.Instant;

public record AdminOrderAssignmentResponse(
        Long assignmentId,
        Long offerId,
        ShipperPublicSummary shipper,
        DeliveryAssignmentStatus status,
        Instant assignedAt,
        Instant pickupArrivedAt,
        Instant pickedUpAt,
        Instant deliveryStartedAt,
        Instant deliveryArrivedAt,
        Instant returnStartedAt,
        Instant endedAt,
        DeliveryAssignmentCancelledBy cancelledBy,
        String cancellationReason
) {
}