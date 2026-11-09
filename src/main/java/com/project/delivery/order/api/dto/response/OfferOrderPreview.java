package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.RouteScope;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;

public record OfferOrderPreview(
        Long orderId,
        String orderCode,
        GoodsType goodsType,
        GoodsWeightTier goodsWeightTier,
        int packageQuantity,
        String goodsDescription,
        String pickupProvinceCode,
        String deliveryProvinceCode,
        RouteScope routeScope,
        long distanceMeters,
        long routeDurationSeconds,
        ShippingFeePayer shippingFeePayer,
        ShippingFeePaymentMethod shippingFeePaymentMethod,
        Long grossShippingFee,
        Long shippingDiscountAmount,
        Long payableShippingFee,
        Long returnFeeAmount,
        Integer returnFeeRatePercent,
        ShippingFeePayer returnFeePayer,
        ExpectedOrderCashFlowResponse expectedCashFlow,
        String currency
) {
}
