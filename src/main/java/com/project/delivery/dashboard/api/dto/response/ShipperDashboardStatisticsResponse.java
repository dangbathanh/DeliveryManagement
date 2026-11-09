package com.project.delivery.dashboard.api.dto.response;

public record ShipperDashboardStatisticsResponse(
        long activeAccounts,
        long online,
        long offline,
        long withActiveAssignment
) {
}
