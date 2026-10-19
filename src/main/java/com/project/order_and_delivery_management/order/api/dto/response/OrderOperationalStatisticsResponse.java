package com.project.order_and_delivery_management.order.api.dto.response;

public record OrderOperationalStatisticsResponse(
        long total,
        long pendingPayment,
        long created,
        long assigned,
        long pickedUp,
        long inDelivery,
        long delivered,
        long returning,
        long returned,
        long cancelled
) {
}
