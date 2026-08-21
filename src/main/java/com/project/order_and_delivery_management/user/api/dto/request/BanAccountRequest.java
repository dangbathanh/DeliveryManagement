package com.project.order_and_delivery_management.user.api.dto.request;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BanAccountRequest(
        @NotBlank
        @Size(max = BaseConstant.ACCOUNT_RESTRICTION_REASON_MAX_LENGTH)
        String reason
) {
}