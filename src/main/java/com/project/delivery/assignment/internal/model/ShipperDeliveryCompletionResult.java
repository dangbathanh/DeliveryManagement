package com.project.delivery.assignment.internal.model;

import com.project.delivery.assignment.api.dto.response.ShipperDeliveryCompletionResponse;

public record ShipperDeliveryCompletionResult(
        ShipperDeliveryCompletionResponse response,
        boolean newlyCompleted
) {
}