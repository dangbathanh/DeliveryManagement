package com.project.order_and_delivery_management.assignment.api.service;

import com.project.order_and_delivery_management.assignment.api.dto.response.AssignmentOperationalStatisticsResponse;
import com.project.order_and_delivery_management.assignment.api.dto.response.AssignmentPeriodStatisticsResponse;

import java.time.Instant;

public interface AssignmentOperationalStatisticsService {

    AssignmentOperationalStatisticsResponse getStatistics();

    AssignmentPeriodStatisticsResponse getPeriodStatistics(
            Instant from,
            Instant to
    );
}
