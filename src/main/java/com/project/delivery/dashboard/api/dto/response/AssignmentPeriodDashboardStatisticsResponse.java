package com.project.delivery.dashboard.api.dto.response;

public record AssignmentPeriodDashboardStatisticsResponse(
        long created,
        long completed,
        long cancelled,
        Long averagePickupWaitSeconds,
        Long averageDeliverySeconds,
        Long averageReturnSeconds
) {
}
