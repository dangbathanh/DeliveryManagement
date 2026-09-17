package com.project.order_and_delivery_management.assignment.internal.model;

import com.project.order_and_delivery_management.assignment.api.dto.response.ShipperDeliveryCompletionResponse;

public record ShipperDeliveryCompletionResult(
        ShipperDeliveryCompletionResponse response,
        boolean newlyCompleted
) {
}