package com.project.delivery.admin.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminBanAccountRequest(
        @NotBlank
        @Size(max = BaseConstant.ACCOUNT_RESTRICTION_REASON_MAX_LENGTH)
        String reason
) {
}
