package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.RouteScope;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import com.project.delivery.order.api.dto.response.ExpectedOrderCashFlowResponse;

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