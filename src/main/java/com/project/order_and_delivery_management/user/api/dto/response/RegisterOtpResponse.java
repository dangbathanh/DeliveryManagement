package com.project.order_and_delivery_management.user.api.dto.response;

public record RegisterOtpResponse(
        String email,
        Integer otpExpiresInSeconds,
        Integer resendAvailableInSeconds,
        Integer registrationSessionExpiresInSeconds
) {}
