package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.OrderStatus;

import java.time.Instant;

public record ShipperDeliveryStartResponse(
        Long assignmentId,
        Long orderId,
        OrderStatus orderStatus,
        Instant deliveryStartedAt
) {
}