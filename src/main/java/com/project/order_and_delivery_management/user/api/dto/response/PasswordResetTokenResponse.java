package com.project.order_and_delivery_management.user.api.dto.response;

public record PasswordResetTokenResponse(
        String resetToken,
        long expiresInSeconds
) {
}