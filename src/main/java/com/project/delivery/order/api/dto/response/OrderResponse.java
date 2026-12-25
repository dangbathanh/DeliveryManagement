package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.OrderStatus;

import java.time.Instant;

public record OrderResponse(
        Long id,
        String orderCode,
        OrderStatus status,
        DeliveryServiceType serviceType,
        OrderAddressResponse from,
        OrderAddressResponse to,
        long distanceMeters,
        OrderGoodsResponse goods,
        Long goodsCollectionAmount,
        OrderShippingFeeResponse shippingFee,
        String voucherCode,
        String notes,
        CustomerOrderMatchingResponse matching,
        OrderDeliveryFailureResponse deliveryFailure,
        Instant paymentDueAt,
        Instant createdAt
) {
}
