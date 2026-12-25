package com.project.delivery.shipper.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ShipperForgotPasswordRequest(
        @NotBlank
        @Email
        String email
) {
}