package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.cod.api.dto.response.CodReturnSnapshot;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.constant.DeliveryFailureReason;
import com.project.order_and_delivery_management.core.constant.OrderStatus;

import java.time.Instant;
import java.util.List;

public record ShipperReturnResponse(
        Long assignmentId,
        Long orderId,
        OrderStatus orderStatus,
        DeliveryAssignmentStatus assignmentStatus,
        DeliveryFailureReason failureReason,
        String failureNote,
        Instant returnStartedAt,
        Instant returnedAt,
        CodReturnSnapshot returnCashFlow,
        List<Long> failureProofIds,
        List<Long> returnProofIds
) {
}