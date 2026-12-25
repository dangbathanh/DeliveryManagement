package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;

import java.math.BigDecimal;
import java.time.Instant;

public record ShipperOfferResponse(
        Long offerId,
        String orderCode,
        Instant offeredAt,
        Instant expiresAt,
        long pickupDistanceMeters,
        long distanceMeters,
        OfferLocation from,
        OfferLocation to,
        OfferGoods goods,
        Long payableShippingFee,
        long estimatedNetEarningAmount,
        ExpectedCashResponse expectedCash
) {

    public record OfferLocation(
            String address,
            BigDecimal latitude,
            BigDecimal longitude
    ) {
    }

    public record OfferGoods(
            GoodsType type,
            GoodsWeightTier weightTier,
            String description
    ) {
    }
}
