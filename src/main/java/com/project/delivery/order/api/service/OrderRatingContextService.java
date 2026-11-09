package com.project.delivery.order.api.service;

import com.project.delivery.order.api.dto.response.OrderRatingContext;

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