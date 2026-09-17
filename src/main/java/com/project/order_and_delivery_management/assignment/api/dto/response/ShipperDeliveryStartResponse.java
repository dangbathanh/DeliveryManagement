package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.OrderStatus;

import java.time.Instant;

public record ShipperDeliveryStartResponse(
        Long assignmentId,
        Long orderId,
        OrderStatus orderStatus,
        Instant deliveryStartedAt
) {
}