package com.project.delivery.assignment.api.dto.response;

public record AssignmentPeriodStatisticsResponse(
        long assignmentsCreated,
        long assignmentsCompleted,
        long assignmentsCancelled,
        Long averagePickupWaitSeconds,
        Long averageDeliverySeconds,
        Long averageReturnSeconds,
        long matchingsAssigned,
        long matchingsExhausted,
        Long averageMatchingSeconds,
        long distinctAssignedShippers,
        long distinctCompletedShippers
) {
}
