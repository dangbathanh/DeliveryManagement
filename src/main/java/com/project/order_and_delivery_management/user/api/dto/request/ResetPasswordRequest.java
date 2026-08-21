package com.project.order_and_delivery_management.user.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(

        @NotBlank
        @Size(max = 500)
        String resetToken,

        @NotBlank
        @Size(min = 8, max = 100)
        String newPassword,

        @NotBlank
        @Size(min = 8, max = 100)
        String confirmPassword

) {
}
