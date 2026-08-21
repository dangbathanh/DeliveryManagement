package com.project.order_and_delivery_management.user.api.dto.request;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record SuspendAccountRequest(
        @NotBlank
        @Size(max = BaseConstant.ACCOUNT_RESTRICTION_REASON_MAX_LENGTH)
        String reason,

        @NotNull
        @Future
        Instant suspendedUntil
) {
}