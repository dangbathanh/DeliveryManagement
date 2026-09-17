package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.cod.api.dto.response.CodRecordedCashFlowTotals;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentCancelledBy;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.order.api.dto.response.OfferOrderPreview;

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