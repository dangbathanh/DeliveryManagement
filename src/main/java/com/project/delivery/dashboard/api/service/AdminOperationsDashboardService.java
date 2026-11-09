package com.project.delivery.dashboard.api.service;

import com.project.delivery.dashboard.api.dto.response.AdminOperationsDashboardResponse;
import com.project.delivery.dashboard.api.dto.response.AdminDetailedStatisticsResponse;

import java.time.Instant;

public interface AdminOperationsDashboardService {

    AdminOperationsDashboardResponse getDashboard();

    AdminDetailedStatisticsResponse getDetailedStatistics(
            Instant from,
            Instant to
    );
}
