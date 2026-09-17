package com.project.order_and_delivery_management.assignment.api.dto.response;

import com.project.order_and_delivery_management.core.constant.DeliveryOfferStatus;
import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.constant.GoodsWeightTier;
import com.project.order_and_delivery_management.core.constant.RouteScope;
import com.project.order_and_delivery_management.core.constant.ShippingFeePayer;
import com.project.order_and_delivery_management.core.constant.ShippingFeePaymentMethod;
import com.project.order_and_delivery_management.order.api.dto.response.ExpectedOrderCashFlowResponse;

import java.time.Instant;

public record ShipperOfferResponse(
        Long offerId,
        Long orderId,
        String orderCode,
        DeliveryOfferStatus status,
        long pickupDistanceMeters,
        Instant offeredAt,
        Instant expiresAt,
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
        ExpectedOrderCashFlowResponse expectedCashFlow,
        String currency
) {
}