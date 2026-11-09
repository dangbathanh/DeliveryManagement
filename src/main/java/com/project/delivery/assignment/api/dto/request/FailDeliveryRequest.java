package com.project.delivery.assignment.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryFailureReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FailDeliveryRequest(
        @NotNull
        DeliveryFailureReason reason,

        @Size(max = BaseConstant.DELIVERY_FAILURE_NOTE_MAX_LENGTH)
        String note
) {
    public FailDeliveryRequest {
        note = note == null || note.isBlank() ? null : note.trim();
    }
}