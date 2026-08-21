package com.project.order_and_delivery_management.order.api.service;

import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.order_and_delivery_management.order.api.dto.response.CustomerOrderSummaryResponse;
import com.project.order_and_delivery_management.order.api.dto.response.OrderResponse;

import java.time.Instant;

public interface CustomerOrderService {

    OrderResponse createOrder(
            Long customerId,
            CreateCustomerOrderRequest request
    );

    PagedData<CustomerOrderSummaryResponse> getOrders(
            Long customerId,
            OrderStatus status,
            String orderCode,
            Instant createdFrom,
            Instant createdTo,
            int page,
            int size
    );

    OrderResponse getOrder(Long customerId, Long orderId);

    OrderResponse cancelOrder(
            Long customerId,
            Long orderId,
            String reason
    );

}