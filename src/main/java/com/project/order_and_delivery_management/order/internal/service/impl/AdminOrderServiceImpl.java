package com.project.order_and_delivery_management.order.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.response.AdminOrderAssignmentResponse;
import com.project.order_and_delivery_management.assignment.api.dto.response.OrderMatchingView;
import com.project.order_and_delivery_management.assignment.api.service.AdminAssignmentQueryService;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.order.api.dto.response.AdminOrderDetailResponse;
import com.project.order_and_delivery_management.order.api.dto.response.AdminOrderSummaryResponse;
import com.project.order_and_delivery_management.order.api.service.AdminOrderService;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.mapper.OrderMapper;
import com.project.order_and_delivery_management.order.internal.model.AdminOrderQueryCriteria;
import com.project.order_and_delivery_management.order.internal.repository.AdminOrderSpecifications;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import com.project.order_and_delivery_management.order.internal.service.OrderMatchingViewResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminOrderServiceImpl implements AdminOrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final OrderMatchingViewResolver matchingViewResolver;
    private final AdminAssignmentQueryService assignmentQueryService;

    @Override
    @Transactional(readOnly = true)
    public PagedData<AdminOrderSummaryResponse> getOrders(
            OrderStatus status,
            String orderCode,
            Long customerId,
            Long receiverCustomerId,
            Instant createdFrom,
            Instant createdTo,
            int page,
            int size
    ) {
        AdminOrderQueryCriteria criteria =
                AdminOrderQueryCriteria.of(
                        status,
                        orderCode,
                        customerId,
                        receiverCustomerId,
                        createdFrom,
                        createdTo,
                        page,
                        size
                );

        Page<Order> orders = orderRepository.findAll(
                AdminOrderSpecifications.from(criteria),
                criteria.pageRequest()
        );

        List<Order> content = orders.getContent();

        Map<Long, OrderMatchingView> matchingViews =
                matchingViewResolver.resolveAll(content);

        List<AdminOrderSummaryResponse> responses =
                content.stream()
                        .map(order ->
                                orderMapper.toAdminSummaryResponse(
                                        order,
                                        matchingViews.get(order.getId())
                                )
                        )
                        .toList();

        return PagedData.<AdminOrderSummaryResponse>builder()
                .page(orders.getNumber())
                .size(orders.getSize())
                .totalElements(orders.getTotalElements())
                .totalPages(orders.getTotalPages())
                .content(responses)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AdminOrderDetailResponse getOrder(Long orderId) {
        validateOrderId(orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        return orderMapper.toAdminDetailResponse(
                order,
                matchingViewResolver.resolveOne(order.getId())
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PagedData<AdminOrderAssignmentResponse> getAssignments(
            Long orderId,
            int page,
            int size
    ) {
        validateOrderId(orderId);

        if (!orderRepository.existsById(orderId)) {
            throw new BusinessException(
                    HttpStatus.NOT_FOUND,
                    ErrorCode.ORDER_NOT_FOUND
            );
        }

        return assignmentQueryService.getOrderAssignments(
                orderId,
                page,
                size
        );
    }

    private void validateOrderId(Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }
}