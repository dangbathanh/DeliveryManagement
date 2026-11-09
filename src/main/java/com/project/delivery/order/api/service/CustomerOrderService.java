package com.project.delivery.order.api.service;

import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.delivery.order.api.dto.response.CustomerOrderSummaryResponse;
import com.project.delivery.order.api.dto.response.OrderOutcomeVerificationResponse;
import com.project.delivery.order.api.dto.response.OrderResponse;

import java.time.Instant;
import com.project.delivery.order.api.dto.request.PreviewCustomerOrderPricingRequest;
import com.project.delivery.order.api.dto.response.CustomerOrderPricingPreviewResponse;

public interface CustomerOrderService {

    CustomerOrderPricingPreviewResponse previewOrder(
            Long customerId,
            PreviewCustomerOrderPricingRequest request
    );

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

    OrderOutcomeVerificationResponse confirmDeliveryReceived(
            Long customerId,
            Long orderId
    );

    OrderOutcomeVerificationResponse confirmReturnReceived(
            Long customerId,
            Long orderId
    );

}
