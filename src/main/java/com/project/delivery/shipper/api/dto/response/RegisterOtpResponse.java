package com.project.delivery.shipper.api.dto.response;

public record RegisterOtpResponse(
        String email,
        Integer otpExpiresInSeconds,
        Integer resendAvailableInSeconds,
        Integer registrationSessionExpiresInSeconds
) {}
