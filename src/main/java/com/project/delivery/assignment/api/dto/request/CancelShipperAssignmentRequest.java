package com.project.delivery.assignment.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.validation.constraints.Size;

public record CancelShipperAssignmentRequest(
        @Size(
                max = BaseConstant
                        .ASSIGNMENT_CANCELLATION_REASON_MAX_LENGTH
        )
        String reason
) {
}