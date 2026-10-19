package com.project.order_and_delivery_management.order.api.dto.response;

public record OrderPeriodStatisticsResponse(
        long created,
        long delivered,
        long returned,
        long cancelled
) {
}
