package com.project.delivery.customer.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerVerifyRegistrationOtpRequest(
        @Email @NotBlank String email,
        @NotBlank @Size(min = 6, max = 6) String otp,
        @NotBlank @Size(min = 8, max = 100) String password
) {
}
