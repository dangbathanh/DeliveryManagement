package com.project.order_and_delivery_management.order.api.dto.response;

import com.project.order_and_delivery_management.core.constant.GoodsType;
import com.project.order_and_delivery_management.core.constant.GoodsWeightTier;
import com.project.order_and_delivery_management.core.constant.OrderPaymentMethod;
import com.project.order_and_delivery_management.core.constant.OrderStatus;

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
        OrderPaymentMethod paymentMethod,
        Long grossShippingFee,
        Long shippingDiscountAmount,
        Long payableShippingFee,
        Long totalPayableAmount,
        Instant paymentDueAt,

        Instant createdAt
) {
}