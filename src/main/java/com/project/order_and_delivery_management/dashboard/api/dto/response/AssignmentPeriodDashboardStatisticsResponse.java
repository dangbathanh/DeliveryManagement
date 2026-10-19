package com.project.order_and_delivery_management.dashboard.api.dto.response;

public record AssignmentPeriodDashboardStatisticsResponse(
        long created,
        long completed,
        long cancelled,
        Long averagePickupWaitSeconds,
        Long averageDeliverySeconds,
        Long averageReturnSeconds
) {
}
