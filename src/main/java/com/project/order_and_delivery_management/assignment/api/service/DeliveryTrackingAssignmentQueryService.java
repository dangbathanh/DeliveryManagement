package com.project.order_and_delivery_management.assignment.api.service;

import com.project.order_and_delivery_management.assignment.api.dto.response.DeliveryTrackingAssignmentContext;

public interface DeliveryTrackingAssignmentQueryService {

    DeliveryTrackingAssignmentContext requireActiveForShipper(
            Long assignmentId,
            Long shipperId
    );

    DeliveryTrackingAssignmentContext requireActiveForOrder(
            Long orderId
    );
}