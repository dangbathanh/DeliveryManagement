package com.project.delivery.assignment.api.service;

import com.project.delivery.assignment.api.dto.response.AdminOrderAssignmentResponse;
import com.project.delivery.core.model.PagedData;

public interface AdminAssignmentQueryService {

    PagedData<AdminOrderAssignmentResponse> getOrderAssignments(
            Long orderId,
            int page,
            int size
    );
}