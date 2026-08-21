package com.project.order_and_delivery_management.user.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateCustomerProfileRequest(
        @NotBlank
        @Size(max = 100)
        String username,

        @Past
        LocalDate dateOfBirth
) {
}