package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.core.constant.*;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        Long id,
        String orderCode,
        Long customerId,
        OrderStatus status,
        DeliveryServiceType serviceType,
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
        Long pricingRateCardId,
        String pricingCurrency,
        Long grossShippingFee,
        String voucherCode,
        Long shippingDiscountAmount,
        Long payableShippingFee,
        Long returnFeeAmount,
        ShippingFeePayer returnFeePayer,
        ExpectedOrderCashFlowResponse expectedCashFlow,
        Instant paymentDueAt,

        Instant createdAt,

        OrderMatchingView matching,

        DeliveryFailureReason deliveryFailureReason,
        String deliveryFailureNote,
        Instant returnStartedAt,
        Instant returnedAt
) {
}
