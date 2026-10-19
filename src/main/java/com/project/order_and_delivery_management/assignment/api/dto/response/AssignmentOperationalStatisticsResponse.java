package com.project.order_and_delivery_management.assignment.api.dto.response;

public record AssignmentOperationalStatisticsResponse(
        long active,
        long completed,
        long cancelled,
        long offeringMatchings,
        long exhaustedMatchings
) {
}
