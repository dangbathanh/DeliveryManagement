package com.project.order_and_delivery_management.dashboard.api.dto.response;

public record ShipperDashboardStatisticsResponse(
        long activeAccounts,
        long online,
        long offline,
        long withActiveAssignment
) {
}
