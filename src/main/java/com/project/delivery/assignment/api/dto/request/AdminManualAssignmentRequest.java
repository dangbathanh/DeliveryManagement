package com.project.delivery.assignment.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AdminManualAssignmentRequest(
        @NotNull
        @Positive
        Long shipperId,

        @Size(
                max = BaseConstant
                        .ASSIGNMENT_CANCELLATION_REASON_MAX_LENGTH
        )
        String reason
) {
}