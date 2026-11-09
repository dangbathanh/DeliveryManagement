package com.project.delivery.assignment.internal.model;

import com.project.delivery.assignment.internal.entity.DeliveryAssignment;

public record AdminManualAssignmentResult(
        DeliveryAssignment assignment,
        boolean changed
) {
}