package com.project.delivery.dashboard.api.dto.response;

public record AssignmentDashboardStatisticsResponse(
        long active,
        long completed,
        long cancelled
) {
}
