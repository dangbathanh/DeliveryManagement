package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.cod.api.dto.response.CodReturnSnapshot;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.order.api.dto.response.AssignedOrderSnapshot;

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