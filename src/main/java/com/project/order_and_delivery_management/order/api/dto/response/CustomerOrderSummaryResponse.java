package com.project.order_and_delivery_management.order.api.dto.response;

import com.project.order_and_delivery_management.assignment.api.dto.response.OrderMatchingView;
import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.constant.GoodsWeightTier;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.constant.ShippingFeePayer;
import com.project.order_and_delivery_management.core.constant.ShippingFeePaymentMethod;

import java.time.Instant;

public record CustomerOrderSummaryResponse(
        Long id,
        String orderCode,
        OrderStatus status,
        GoodsType goodsType,
        GoodsWeightTier goodsWeightTier,
        int packageQuantity,

        String receiverName,
        String receiverPhone,
        String deliveryDetailAddress,
        String deliveryProvinceCode,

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