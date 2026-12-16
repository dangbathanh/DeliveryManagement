package com.project.delivery.pricing.api.dto.response;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.ShippingRateCardStatus;

import java.time.Instant;

public record ShippingRateCardSummaryResponse(
        Long id,
        DeliveryServiceType serviceType,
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