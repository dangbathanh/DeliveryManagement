package com.project.delivery.order.api.dto.response;

import com.project.delivery.core.constant.OrderStatus;

public record DeliveryTrackingOrderContext(
        Long orderId,
        Long customerId,
        Long receiverCustomerId,
        OrderStatus status
) {
}