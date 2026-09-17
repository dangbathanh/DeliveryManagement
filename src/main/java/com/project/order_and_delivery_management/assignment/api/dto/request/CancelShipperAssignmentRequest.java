package com.project.order_and_delivery_management.assignment.api.dto.request;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import jakarta.validation.constraints.Size;

public record CancelShipperAssignmentRequest(
        @Size(
                max = BaseConstant
                        .ASSIGNMENT_CANCELLATION_REASON_MAX_LENGTH
        )
        String reason
) {
}