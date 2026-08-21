package com.project.order_and_delivery_management.order.api.dto.request;

import jakarta.validation.constraints.Size;

public record CancelOrderRequest(
        @Size(max = 500)
        String reason
) {
}
