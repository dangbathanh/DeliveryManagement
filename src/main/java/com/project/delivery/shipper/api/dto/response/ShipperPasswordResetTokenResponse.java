package com.project.delivery.shipper.api.dto.response;

public record ShipperPasswordResetTokenResponse(
        String resetToken,
        long expiresInSeconds
) {
}