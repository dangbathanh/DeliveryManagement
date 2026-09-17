package com.project.order_and_delivery_management.order.api.dto.response;

import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.constant.GoodsWeightTier;
import com.project.order_and_delivery_management.core.constant.RouteScope;
import com.project.order_and_delivery_management.core.constant.ShippingFeePayer;
import com.project.order_and_delivery_management.core.constant.ShippingFeePaymentMethod;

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
