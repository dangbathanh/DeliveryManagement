package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.*;

import java.math.BigDecimal;
import java.time.Instant;

public record AssignedOrderSnapshot(
        Long orderId,
        String orderCode,
        OrderStatus status,
        OrderVehicleType vehicleType,
        GoodsType goodsType,
        GoodsWeightTier goodsWeightTier,
        Long declaredGoodsValue,
        Long goodsCollectionAmount,
        ShippingFeePayer shippingFeePayer,
        ShippingFeePaymentMethod shippingFeePaymentMethod,
        int packageQuantity,
        String goodsDescription,
        String notes,

        String senderName,
        String senderPhone,
        String pickupAddress,
        BigDecimal pickupLatitude,
        BigDecimal pickupLongitude,

        String receiverName,
        String receiverPhone,
        String deliveryAddress,
        BigDecimal deliveryLatitude,
        BigDecimal deliveryLongitude,

        long distanceMeters,
        long routeDurationSeconds,
        Long grossShippingFee,
        Long shippingDiscountAmount,
        Long payableShippingFee,
        Long returnFeeAmount,
        Integer returnFeeRatePercent,
        ShippingFeePayer returnFeePayer,
        ExpectedOrderCashFlowResponse expectedCashFlow,
        String currency,

        DeliveryFailureReason deliveryFailureReason,
        String deliveryFailureNote,
        Instant returnStartedAt,
        Instant returnedAt
) {
}
