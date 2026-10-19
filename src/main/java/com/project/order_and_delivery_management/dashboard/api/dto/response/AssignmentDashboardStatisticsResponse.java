package com.project.order_and_delivery_management.dashboard.api.dto.response;

public record AssignmentDashboardStatisticsResponse(
        long active,
        long completed,
        long cancelled
) {
}
