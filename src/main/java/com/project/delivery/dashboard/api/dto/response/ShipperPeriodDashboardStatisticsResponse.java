package com.project.delivery.dashboard.api.dto.response;

public record ShipperPeriodDashboardStatisticsResponse(
        long currentlyActiveAccounts,
        long currentlyOnline,
        long currentlyOffline,
        long currentlyWithActiveAssignment,
        long distinctAssignedInPeriod,
        long distinctCompletedInPeriod
) {
}
