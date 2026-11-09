package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.cod.api.dto.response.CodReturnSnapshot;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.order.api.dto.response.AssignedOrderSnapshot;

import java.time.Instant;

public record ShipperAssignmentResponse(
        Long assignmentId,
        Long offerId,
        DeliveryAssignmentStatus status,
        Instant assignedAt,
        Instant pickedUpAt,
        Instant deliveryStartedAt,
        Instant returnStartedAt,
        AssignedOrderSnapshot order,
        CodReturnSnapshot returnCashFlow
) {
}