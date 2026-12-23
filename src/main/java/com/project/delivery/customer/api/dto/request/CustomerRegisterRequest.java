package com.project.delivery.customer.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRegisterRequest(
        @Email @NotBlank String email,
        @NotBlank @Size(max = 20) String phoneNumber,
        @NotBlank @Size(max = 100) String username
) {}
