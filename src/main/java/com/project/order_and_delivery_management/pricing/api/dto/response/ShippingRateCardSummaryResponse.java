package com.project.order_and_delivery_management.pricing.api.dto.response;

import com.project.order_and_delivery_management.core.constant.ShippingRateCardStatus;

import java.time.Instant;

public record ShippingRateCardSummaryResponse(
        Long id,
        String code,
        String name,
        long versionNumber,
        ShippingRateCardStatus status,
        String currency,
        Long lockVersion,
        Instant activatedAt,
        Instant retiredAt,
        Instant createdAt
) {
}