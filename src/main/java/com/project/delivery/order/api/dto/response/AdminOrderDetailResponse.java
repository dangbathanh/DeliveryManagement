package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.core.constant.*;

import java.math.BigDecimal;
import java.time.Instant;

public record AdminOrderDetailResponse(
        Long id,
        String orderCode,
        Long customerId,
        OrderStatus status,

        DeliveryServiceType serviceType,
        GoodsType goodsType,
        GoodsWeightTier goodsWeightTier,
        Long declaredGoodsValue,
        Long goodsCollectionAmount,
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

        Long pricingRateCardId,
        String pricingCurrency,
        Long grossShippingFee,

        String voucherCode,
        Long shippingDiscountAmount,
        Long payableShippingFee,

        ShippingFeePayer shippingFeePayer,
        ShippingFeePaymentMethod shippingFeePaymentMethod,
        Instant paymentDueAt,

        Long returnFeeAmount,
        ShippingFeePayer returnFeePayer,
        ExpectedOrderCashFlowResponse expectedCashFlow,

        Instant pickedUpAt,
        Instant deliveryStartedAt,
        Instant deliveredAt,

        Instant cancelledAt,
        OrderCancelledBy cancelledBy,
        String cancellationReason,

        DeliveryFailureReason deliveryFailureReason,
        String deliveryFailureNote,
        Instant returnStartedAt,
        Instant returnedAt,

        Instant createdAt,
        Instant updatedAt,

        OrderMatchingView matching
) {
}