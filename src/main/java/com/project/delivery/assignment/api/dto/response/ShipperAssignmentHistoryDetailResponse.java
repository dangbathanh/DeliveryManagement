package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.DeliveryAssignmentCancelledBy;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;

import java.time.Instant;
import java.util.List;

public record ShipperAssignmentHistoryDetailResponse(
        Long assignmentId,
        Long offerId,
        DeliveryAssignmentStatus status,
        Instant assignedAt,
        Instant pickupArrivedAt,
        Instant pickedUpAt,
        Instant deliveryStartedAt,
        Instant deliveryArrivedAt,
        Instant returnStartedAt,
        Instant endedAt,
        DeliveryAssignmentCancelledBy cancelledBy,
        String cancellationReason,

        ShipperOrderResponse order,
        AssignmentCashFlowResponse cashFlow,

        List<DeliveryProofMetadataResponse> proofs
) {
}