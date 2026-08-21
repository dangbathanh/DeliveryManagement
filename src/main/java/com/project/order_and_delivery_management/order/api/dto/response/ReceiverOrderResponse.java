package com.project.order_and_delivery_management.order.api.dto.response;

import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.constant.GoodsWeightTier;
import com.project.order_and_delivery_management.core.constant.OrderCancelledBy;
import com.project.order_and_delivery_management.core.constant.OrderPaymentMethod;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.constant.OrderVehicleType;
import com.project.order_and_delivery_management.core.constant.RouteScope;

import java.math.BigDecimal;
import java.time.Instant;

public record ReceiverOrderResponse(
        Long id,
        String orderCode,
        OrderStatus status,
        OrderVehicleType vehicleType,
        GoodsType goodsType,
        GoodsWeightTier goodsWeightTier,
        int packageQuantity,
        String goodsDescription,
        String notes,

        String senderName,
        String senderPhone,
        String pickupDetailAddress,
        String pickupMapAddress,
        String pickupProvinceCode,
        BigDecimal pickupLatitude,
        BigDecimal pickupLongitude,

        String receiverName,
        String receiverPhone,
        String deliveryDetailAddress,
        String deliveryMapAddress,
        String deliveryProvinceCode,
        BigDecimal deliveryLatitude,
        BigDecimal deliveryLongitude,

        RouteScope routeScope,
        long distanceMeters,
        long routeDurationSeconds,

        Long declaredGoodsValue,
        Long goodsCollectionAmount,
        OrderPaymentMethod paymentMethod,
        String pricingCurrency,
        Long grossShippingFee,
        String voucherCode,
        Long shippingDiscountAmount,
        Long payableShippingFee,
        Long totalPayableAmount,
        Instant paymentDueAt,

        Instant cancelledAt,
        OrderCancelledBy cancelledBy,
        String cancellationReason,

        Instant createdAt
) {
}