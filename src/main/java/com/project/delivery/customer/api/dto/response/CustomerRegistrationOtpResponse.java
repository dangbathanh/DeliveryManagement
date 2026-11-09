package com.project.delivery.customer.api.dto.response;

public record CustomerRegistrationOtpResponse(
        String email,
        Integer otpExpiresInSeconds,
        Integer resendAvailableInSeconds,
        Integer registrationSessionExpiresInSeconds
) {
}
