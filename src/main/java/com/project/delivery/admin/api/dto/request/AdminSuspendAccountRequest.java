package com.project.delivery.admin.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record AdminSuspendAccountRequest(
        @NotBlank
        @Size(max = BaseConstant.ACCOUNT_RESTRICTION_REASON_MAX_LENGTH)
        String reason,

        @NotNull
        @Future
        Instant suspendedUntil
) {
}
