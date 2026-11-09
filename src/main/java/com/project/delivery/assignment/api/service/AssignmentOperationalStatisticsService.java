package com.project.delivery.assignment.api.service;

import com.project.delivery.assignment.api.dto.response.AssignmentOperationalStatisticsResponse;
import com.project.delivery.assignment.api.dto.response.AssignmentPeriodStatisticsResponse;

import java.time.Instant;

public interface AssignmentOperationalStatisticsService {

    AssignmentOperationalStatisticsResponse getStatistics();

    AssignmentPeriodStatisticsResponse getPeriodStatistics(
            Instant from,
            Instant to
    );
}
