package com.project.delivery.shipper.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectShipperRegistrationRequest(
        @NotBlank
        @Size(max = 500)
        String rejectionReason
) {
}