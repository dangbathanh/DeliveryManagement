package com.project.delivery.shipper.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmitShipperRegistrationRequest(
        @NotBlank @Size(max = 255)
        String fullName,

        @NotBlank @Size(max = 50)
        String vehicleType,

        @NotBlank @Size(max = 50)
        String licensePlate,

        @NotBlank @Size(max = 50)
        String driverLicenseNumber
) {
}