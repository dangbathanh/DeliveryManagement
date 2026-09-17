package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.cod.api.dto.response.CodAssignmentCashFlowSnapshot;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentCancelledBy;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.order.api.dto.response.AssignedOrderSnapshot;
import com.project.order_and_delivery_management.order.api.dto.response.OfferOrderPreview;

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