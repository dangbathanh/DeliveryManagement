package com.project.delivery.customer.api.dto.response;

public record CustomerPasswordResetTokenResponse(
        String resetToken,
        long expiresInSeconds
) {
}
