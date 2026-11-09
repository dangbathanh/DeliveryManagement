package com.project.delivery.assignment.api.dto.response;

public record AssignmentOperationalStatisticsResponse(
        long active,
        long completed,
        long cancelled,
        long offeringMatchings,
        long exhaustedMatchings
) {
}
