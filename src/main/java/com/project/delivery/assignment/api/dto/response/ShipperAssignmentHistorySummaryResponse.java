package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.cod.api.dto.response.CodRecordedCashFlowTotals;
import com.project.delivery.core.constant.DeliveryAssignmentCancelledBy;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.order.api.dto.response.OfferOrderPreview;

import java.time.Instant;

public record ShipperAssignmentHistorySummaryResponse(
        Long assignmentId,
        Long offerId,
        DeliveryAssignmentStatus status,
        Instant assignedAt,
        Instant endedAt,
        DeliveryAssignmentCancelledBy cancelledBy,
        OfferOrderPreview order,
        CodRecordedCashFlowTotals cashFlow
) {
}