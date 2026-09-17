package com.project.order_and_delivery_management.order.api.dto.response;

import com.project.order_and_delivery_management.assignment.api.dto.response.OrderMatchingView;
import com.project.order_and_delivery_management.core.constant.*;

import java.math.BigDecimal;
import java.time.Instant;

public record AdminOrderDetailResponse(
        Long id,
        String orderCode,
        Long customerId,
        Long receiverCustomerId,
        OrderStatus status,

        OrderVehicleType vehicleType,
        GoodsType goodsType,
        GoodsWeightTier goodsWeightTier,
        Long declaredGoodsValue,
        Long goodsCollectionAmount,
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

        ShippingFeePayer shippingFeePayer,
        ShippingFeePaymentMethod shippingFeePaymentMethod,
        Instant paymentDueAt,

        Long returnFeeAmount,
        Integer returnFeeRatePercent,
        ShippingFeePayer returnFeePayer,
        ExpectedOrderCashFlowResponse expectedCashFlow,

        Instant pickedUpAt,
        Instant deliveryStartedAt,
        Instant deliveredAt,

        Instant cancelledAt,
        OrderCancelledBy cancelledBy,
        Long cancelledByCustomerId,
        String cancellationReason,

        DeliveryFailureReason deliveryFailureReason,
        String deliveryFailureNote,
        Instant returnStartedAt,
        Instant returnedAt,

        Instant createdAt,
        Instant updatedAt,

        OrderMatchingView matching,
        OrderOutcomeVerificationResponse outcomeVerification
) {
}