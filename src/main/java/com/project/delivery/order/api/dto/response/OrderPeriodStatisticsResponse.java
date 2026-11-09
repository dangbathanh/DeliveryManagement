package com.project.delivery.order.api.dto.response;

public record OrderPeriodStatisticsResponse(
        long created,
        long delivered,
        long returned,
        long cancelled
) {
}
