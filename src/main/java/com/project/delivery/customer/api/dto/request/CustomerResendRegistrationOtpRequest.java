package com.project.delivery.customer.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record CustomerResendRegistrationOtpRequest(
        @Email @NotBlank String email
) {
}
