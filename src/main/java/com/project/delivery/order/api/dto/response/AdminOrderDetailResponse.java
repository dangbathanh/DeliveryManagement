package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.OrderStatus;

import java.time.Instant;

public record AdminOrderDetailResponse(
        Long id,
        String orderCode,
        Long customerId,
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
        AdminOrderMatchingResponse matching,
        OrderTimelineResponse timeline,
        OrderDeliveryFailureResponse deliveryFailure,
        OrderCancellationResponse cancellation,
        Instant paymentDueAt,
        Instant createdAt
) {
}
