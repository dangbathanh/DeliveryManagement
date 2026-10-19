package com.project.order_and_delivery_management.dashboard.api.dto.response;

public record ShipperPeriodDashboardStatisticsResponse(
        long currentlyActiveAccounts,
        long currentlyOnline,
        long currentlyOffline,
        long currentlyWithActiveAssignment,
        long distinctAssignedInPeriod,
        long distinctCompletedInPeriod
) {
}
