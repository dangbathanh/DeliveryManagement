package com.project.order_and_delivery_management.dashboard.api.dto.response;

public record OrderDashboardStatisticsResponse(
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
