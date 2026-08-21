package com.project.order_and_delivery_management.user.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerifyPasswordResetOtpRequest(

        @NotBlank
        @Email
        String email,

        @NotBlank
        @Size(min = 6, max = 6)
        String otp

) {
}