package com.project.order_and_delivery_management.order.api.dto.response;

import com.project.order_and_delivery_management.core.constant.OrderStatus;

public record OrderRatingContext(
        Long orderId,
        Long ownerCustomerId,
        OrderStatus status
) {
}