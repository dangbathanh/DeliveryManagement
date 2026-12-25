package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;

import java.math.BigDecimal;

public record OfferOrderSnapshot(
        Long orderId,
        String orderCode,
        String pickupAddress,
        BigDecimal pickupLatitude,
        BigDecimal pickupLongitude,
        String deliveryAddress,
        BigDecimal deliveryLatitude,
        BigDecimal deliveryLongitude,
        long distanceMeters,
        GoodsType goodsType,
        GoodsWeightTier goodsWeightTier,
        String goodsDescription,
        Long grossShippingFee,
        Long payableShippingFee,
        ExpectedOrderCashFlowResponse expectedCashFlow
) {
}
