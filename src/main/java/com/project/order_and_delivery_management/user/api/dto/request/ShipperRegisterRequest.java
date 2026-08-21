package com.project.order_and_delivery_management.user.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ShipperRegisterRequest(
        @NotBlank @Size(max = 20) String phoneNumber,
        @Email @NotBlank String email,
        @NotBlank @Size(min = 8, max = 100) String password
) {}
