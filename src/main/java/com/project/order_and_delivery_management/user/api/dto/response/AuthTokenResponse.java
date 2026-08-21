package com.project.order_and_delivery_management.user.api.dto.response;

public record AuthTokenResponse(
        String accessToken,
        String refreshToken,
        String role,
        String accountStatus
) {}
