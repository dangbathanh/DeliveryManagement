package com.project.order_and_delivery_management.order.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.order.api.dto.response.ReceiverOrderResponse;
import com.project.order_and_delivery_management.order.api.dto.response.ReceiverOrderSummaryResponse;
import com.project.order_and_delivery_management.order.api.service.ReceiverOrderService;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.mapper.OrderMapper;
import com.project.order_and_delivery_management.order.internal.model.OrderQueryCriteria;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import com.project.order_and_delivery_management.order.internal.repository.OrderSpecifications;
import com.project.order_and_delivery_management.order.internal.service.OrderCancellationTransactionalService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;


@Service
@RequiredArgsConstructor
public class ReceiverOrderServiceImpl
        implements ReceiverOrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final OrderCancellationTransactionalService
            cancellationService;

    @Override
    @Transactional(readOnly = true)
    public PagedData<ReceiverOrderSummaryResponse> getOrders(
            Long receiverCustomerId,
            OrderStatus status,
            String orderCode,
            Instant createdFrom,
            Instant createdTo,
            int page,
            int size
    ) {
        validateReceiverCustomerId(receiverCustomerId);

        OrderQueryCriteria criteria = OrderQueryCriteria.of(
                status,
                orderCode,
                createdFrom,
                createdTo,
                page,
                size
        );

        Page<Order> orders = orderRepository.findAll(
                OrderSpecifications.forReceiver(
                        receiverCustomerId,
                        criteria
                ),
                criteria.pageRequest()
        );

        return PagedData
                .<ReceiverOrderSummaryResponse>builder()
                .page(orders.getNumber())
                .size(orders.getSize())
                .totalElements(orders.getTotalElements())
                .totalPages(orders.getTotalPages())
                .content(
                        orderMapper.toReceiverSummaryResponses(
                                orders.getContent()
                        )
                )
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ReceiverOrderResponse getOrder(
            Long receiverCustomerId,
            Long orderId
    ) {
        validateReceiverCustomerId(receiverCustomerId);
        validateOrderId(orderId);

        Order order = orderRepository
                .findByIdAndReceiverCustomerId(
                        orderId,
                        receiverCustomerId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        return orderMapper.toReceiverResponse(order);
    }

    @Override
    public ReceiverOrderResponse cancelOrder(
            Long receiverCustomerId,
            Long orderId,
            String reason
    ) {
        validateReceiverCustomerId(receiverCustomerId);
        validateOrderId(orderId);

        Order order = cancellationService.cancelReceivedOrder(
                receiverCustomerId,
                orderId,
                reason
        );

        return orderMapper.toReceiverResponse(order);
    }

    private void validateReceiverCustomerId(
            Long receiverCustomerId
    ) {
        if (receiverCustomerId == null
                || receiverCustomerId <= 0) {
            throw new IllegalArgumentException(
                    "Receiver Customer ID must be greater than zero"
            );
        }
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