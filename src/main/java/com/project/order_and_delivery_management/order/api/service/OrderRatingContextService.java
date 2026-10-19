package com.project.order_and_delivery_management.order.api.service;

import com.project.order_and_delivery_management.order.api.dto.response.OrderRatingContext;

public interface OrderRatingContextService {

    OrderRatingContext lockOwnedOrder(
            Long customerId,
            Long orderId
    );

    OrderRatingContext getOwnedOrder(
            Long customerId,
            Long orderId
    );
}