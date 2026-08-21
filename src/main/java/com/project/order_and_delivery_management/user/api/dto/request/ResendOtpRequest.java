package com.project.order_and_delivery_management.user.api.dto.request;

import com.project.order_and_delivery_management.core.constant.RegisterRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ResendOtpRequest(
        @Email @NotBlank String email
        //@NotBlank RegisterRole role
) {}
