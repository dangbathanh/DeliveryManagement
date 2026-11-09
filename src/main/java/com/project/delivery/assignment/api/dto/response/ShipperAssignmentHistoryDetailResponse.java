package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.cod.api.dto.response.CodAssignmentCashFlowSnapshot;
import com.project.delivery.core.constant.DeliveryAssignmentCancelledBy;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.order.api.dto.response.AssignedOrderSnapshot;
import com.project.delivery.order.api.dto.response.OfferOrderPreview;

import java.time.Instant;
import java.util.List;

public record ShipperAssignmentHistoryDetailResponse(
        Long assignmentId,
        Long offerId,
        DeliveryAssignmentStatus status,
        Instant assignedAt,
        Instant pickedUpAt,
        Instant deliveryStartedAt,
        Instant returnStartedAt,
        Instant endedAt,
        DeliveryAssignmentCancelledBy cancelledBy,
        String cancellationReason,

        OfferOrderPreview orderPreview,

        // Chỉ có khi Assignment COMPLETED.
        AssignedOrderSnapshot completedOrder,

        // Chỉ có khi Assignment COMPLETED.
        CodAssignmentCashFlowSnapshot cashFlow,

        List<DeliveryProofMetadataResponse> proofs
) {
}