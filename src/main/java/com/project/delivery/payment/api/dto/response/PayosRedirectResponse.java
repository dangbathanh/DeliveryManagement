package com.project.delivery.payment.api.dto.response;

public record PayosRedirectResponse(
        String callbackType,
        String providerCode,
        String providerPaymentLinkId,
        Boolean cancelled,
        String providerStatus,
        Long paymentAttemptId
) {
}