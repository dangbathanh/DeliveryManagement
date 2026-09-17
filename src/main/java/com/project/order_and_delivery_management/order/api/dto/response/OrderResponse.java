package com.project.order_and_delivery_management.order.api.dto.response;

import com.project.order_and_delivery_management.assignment.api.dto.response.OrderMatchingView;
import com.project.order_and_delivery_management.core.constant.*;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        Long id,
        String orderCode,
        Long customerId,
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
        Long pricingRateCardId,
        String pricingRateCardCode,
        Long pricingRateCardVersion,
        String pricingCurrency,
        Long pricingBaseFee,
        Long pricingDistanceFee,
        Long pricingGoodsSurcharge,
        Long pricingWeightSurcharge,
        Long grossShippingFee,
        Long voucherId,
        String voucherCode,
        VoucherDiscountType voucherDiscountType,
        Long voucherDiscountValue,
        Long voucherMaximumDiscountAmount,
        Long voucherMinimumGrossShippingFee,
        Long shippingDiscountAmount,
        Long payableShippingFee,
        Long returnFeeAmount,
        Integer returnFeeRatePercent,
        ShippingFeePayer returnFeePayer,
        ExpectedOrderCashFlowResponse expectedCashFlow,
        Instant paymentDueAt,

        Instant createdAt,

        OrderMatchingView matching,

        DeliveryFailureReason deliveryFailureReason,
        String deliveryFailureNote,
        Instant returnStartedAt,
        Instant returnedAt,

        OrderOutcomeVerificationResponse outcomeVerification


) {
}
