package com.project.order_and_delivery_management.assignment.api.service;

import com.project.order_and_delivery_management.assignment.api.dto.request.AdminManualAssignmentRequest;
import com.project.order_and_delivery_management.assignment.api.dto.response.AdminManualAssignmentResponse;

public interface AdminAssignmentService {

    AdminManualAssignmentResponse assignManually(
            Long orderId,
            AdminManualAssignmentRequest request
    );
}