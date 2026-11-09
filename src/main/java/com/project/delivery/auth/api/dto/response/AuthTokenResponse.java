package com.project.delivery.auth.api.dto.response;

public record AuthTokenResponse(
        String accessToken,
        String refreshToken
) {
}
