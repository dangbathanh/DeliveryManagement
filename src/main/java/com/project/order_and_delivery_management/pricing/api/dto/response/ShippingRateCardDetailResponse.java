package com.project.order_and_delivery_management.pricing.api.dto.response;

import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.constant.GoodsWeightTier;
import com.project.order_and_delivery_management.core.constant.RouteScope;
import com.project.order_and_delivery_management.core.constant.ShippingRateCardStatus;

import java.time.Instant;
import java.util.List;

public record ShippingRateCardDetailResponse(
        Long id,
        String code,
        String name,
        long versionNumber,
        ShippingRateCardStatus status,
        String currency,
        Long lockVersion,
        Instant activatedAt,
        Instant retiredAt,
        Instant createdAt,
        List<ScopeRateResponse> scopeRates,
        List<GoodsSurchargeResponse> goodsSurcharges,
        List<WeightSurchargeResponse> weightSurcharges
) {

    public record ScopeRateResponse(
            RouteScope routeScope,
            long baseDistanceMeters,
            long baseFee,
            List<DistanceTierResponse> distanceTiers
    ) {
    }

    public record DistanceTierResponse(
            long fromDistanceMeters,
            Long toDistanceMeters,
            long feePerStartedKilometer
    ) {
    }

    public record GoodsSurchargeResponse(
            GoodsType goodsType,
            long amount
    ) {
    }

    public record WeightSurchargeResponse(
            GoodsWeightTier weightTier,
            long amount
    ) {
    }
}