package com.project.delivery.pricing.api.dto.response;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.ShippingRateCardStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ShippingRateCardDetailResponse(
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
        Instant createdAt,
        long baseDistanceMeters,
        long baseFee,
        List<DistanceTierResponse> distanceTiers,
        Map<GoodsType, Long> goodsSurcharges,
        Map<GoodsWeightTier, Long> weightSurcharges
) {

    public record DistanceTierResponse(
            Long toDistanceMeters,
            long feePerStartedKilometer
    ) {
    }
}