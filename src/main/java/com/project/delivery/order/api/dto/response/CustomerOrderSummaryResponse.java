package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;

import java.time.Instant;

public record CustomerOrderSummaryResponse(
        Long id,
        String orderCode,
        OrderStatus status,
        DeliveryServiceType serviceType,
        GoodsType goodsType,
        GoodsWeightTier goodsWeightTier,
        int packageQuantity,

        String receiverName,
        String receiverPhone,
        String deliveryAddress,

        Long declaredGoodsValue,
        Long goodsCollectionAmount,
        ShippingFeePayer shippingFeePayer,
        ShippingFeePaymentMethod shippingFeePaymentMethod,
        Long grossShippingFee,
        Long shippingDiscountAmount,
        Long payableShippingFee,
        ExpectedOrderCashFlowResponse expectedCashFlow,
        Instant paymentDueAt,

        Instant createdAt,

        OrderMatchingView matching
) {
}