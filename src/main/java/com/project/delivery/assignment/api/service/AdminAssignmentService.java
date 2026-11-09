package com.project.delivery.assignment.api.service;

import com.project.delivery.assignment.api.dto.request.AdminManualAssignmentRequest;
import com.project.delivery.assignment.api.dto.response.AdminManualAssignmentResponse;

public interface AdminAssignmentService {

    AdminManualAssignmentResponse assignManually(
            Long orderId,
            AdminManualAssignmentRequest request
    );
}