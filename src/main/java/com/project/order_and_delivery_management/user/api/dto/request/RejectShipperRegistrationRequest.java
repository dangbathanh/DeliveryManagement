package com.project.order_and_delivery_management.user.api.dto.request;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectShipperRegistrationRequest(
        @NotBlank
        @Size(max = 500)
        String rejectionReason
) {
}