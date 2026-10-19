package com.project.order_and_delivery_management.dashboard.api.service;

import com.project.order_and_delivery_management.dashboard.api.dto.response.AdminOperationsDashboardResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.AdminDetailedStatisticsResponse;

import java.time.Instant;

public interface AdminOperationsDashboardService {

    AdminOperationsDashboardResponse getDashboard();

    AdminDetailedStatisticsResponse getDetailedStatistics(
            Instant from,
            Instant to
    );
}
