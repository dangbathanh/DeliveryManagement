package com.project.delivery.assignment.api.service;

import com.project.delivery.assignment.api.dto.response.CompletedAssignmentSnapshot;

public interface CompletedAssignmentQueryService {

    CompletedAssignmentSnapshot getCompletedAssignment(
            Long orderId
    );
}