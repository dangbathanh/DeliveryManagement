package com.project.delivery.order.api.service;

import com.project.delivery.assignment.api.dto.response.AdminOrderAssignmentResponse;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.order.api.dto.response.AdminOrderDetailResponse;
import com.project.delivery.order.api.dto.response.AdminOrderSummaryResponse;

import java.time.Instant;

public interface AdminOrderService {

    PagedData<AdminOrderSummaryResponse> getOrders(
            OrderStatus status,
            String orderCode,
            Long customerId,
            Long receiverCustomerId,
            Instant createdFrom,
            Instant createdTo,
            int page,
            int size
    );

    AdminOrderDetailResponse getOrder(Long orderId);

    PagedData<AdminOrderAssignmentResponse> getAssignments(
            Long orderId,
            int page,
            int size
    );

}