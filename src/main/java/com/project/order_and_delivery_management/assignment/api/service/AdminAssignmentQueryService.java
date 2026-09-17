package com.project.order_and_delivery_management.assignment.api.service;

import com.project.order_and_delivery_management.assignment.api.dto.response.AdminOrderAssignmentResponse;
import com.project.order_and_delivery_management.core.model.PagedData;

public interface AdminAssignmentQueryService {

    PagedData<AdminOrderAssignmentResponse> getOrderAssignments(
            Long orderId,
            int page,
            int size
    );
}