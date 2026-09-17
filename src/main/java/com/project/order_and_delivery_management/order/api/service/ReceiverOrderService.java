package com.project.order_and_delivery_management.order.api.service;

import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.order.api.dto.response.OrderOutcomeVerificationResponse;
import com.project.order_and_delivery_management.order.api.dto.response.ReceiverOrderResponse;
import com.project.order_and_delivery_management.order.api.dto.response.ReceiverOrderSummaryResponse;

import java.time.Instant;

public interface ReceiverOrderService {

    PagedData<ReceiverOrderSummaryResponse> getOrders(
            Long receiverCustomerId,
            OrderStatus status,
            String orderCode,
            Instant createdFrom,
            Instant createdTo,
            int page,
            int size
    );

    ReceiverOrderResponse getOrder(
            Long receiverCustomerId,
            Long orderId
    );

    ReceiverOrderResponse cancelOrder(
            Long receiverCustomerId,
            Long orderId,
            String reason
    );

    OrderOutcomeVerificationResponse confirmDeliveryReceived(
            Long receiverCustomerId,
            Long orderId
    );

}