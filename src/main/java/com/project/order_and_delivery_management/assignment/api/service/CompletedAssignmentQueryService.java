package com.project.order_and_delivery_management.assignment.api.service;

import com.project.order_and_delivery_management.assignment.api.dto.response.CompletedAssignmentSnapshot;

public interface CompletedAssignmentQueryService {

    CompletedAssignmentSnapshot getCompletedAssignment(
            Long orderId
    );
}