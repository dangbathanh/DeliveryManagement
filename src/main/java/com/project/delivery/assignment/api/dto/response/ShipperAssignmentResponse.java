package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.DeliveryAssignmentStatus;

import java.time.Instant;

public record ShipperAssignmentResponse(
        Long assignmentId,
        Long offerId,
        DeliveryAssignmentStatus status,
        Instant assignedAt,
        Instant pickupArrivedAt,
        Instant pickedUpAt,
        Instant deliveryStartedAt,
        Instant deliveryArrivedAt,
        Instant returnStartedAt,
        ShipperOrderResponse order,
        AssignmentCashFlowResponse cashFlow,
        ReturnCashObligationResponse returnObligation
) {
}