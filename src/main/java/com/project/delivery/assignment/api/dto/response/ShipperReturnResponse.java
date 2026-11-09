package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.cod.api.dto.response.CodReturnSnapshot;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.DeliveryFailureReason;
import com.project.delivery.core.constant.OrderStatus;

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