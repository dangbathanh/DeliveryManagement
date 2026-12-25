package com.project.delivery.customer.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerLoginRequest(
        @NotBlank
        @Email
        String email,

        @NotBlank
        @Size(max = 100)
        String password

) {
}
