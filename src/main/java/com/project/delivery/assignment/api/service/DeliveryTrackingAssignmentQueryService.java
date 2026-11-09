package com.project.delivery.assignment.api.service;

import com.project.delivery.assignment.api.dto.response.DeliveryTrackingAssignmentContext;

public interface DeliveryTrackingAssignmentQueryService {

    DeliveryTrackingAssignmentContext requireActiveForShipper(
            Long assignmentId,
            Long shipperId
    );

    DeliveryTrackingAssignmentContext requireActiveForOrder(
            Long orderId
    );
}