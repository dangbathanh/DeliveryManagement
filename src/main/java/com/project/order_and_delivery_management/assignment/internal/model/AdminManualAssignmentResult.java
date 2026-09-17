package com.project.order_and_delivery_management.assignment.internal.model;

import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;

public record AdminManualAssignmentResult(
        DeliveryAssignment assignment,
        boolean changed
) {
}