package com.project.delivery.order.internal.service.impl;

import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.order.api.dto.response.OrderOutcomeVerificationResponse;
import com.project.delivery.order.api.dto.response.ReceiverOrderResponse;
import com.project.delivery.order.api.dto.response.ReceiverOrderSummaryResponse;
import com.project.delivery.order.api.service.ReceiverOrderService;
import com.project.delivery.order.internal.entity.Order;
import com.project.delivery.order.internal.mapper.OrderMapper;
import com.project.delivery.order.internal.model.OrderQueryCriteria;
import com.project.delivery.order.internal.repository.OrderRepository;
import com.project.delivery.order.internal.repository.OrderSpecifications;
import com.project.delivery.order.internal.service.OrderCancellationTransactionalService;
import com.project.delivery.order.internal.service.OrderMatchingViewResolver;
import com.project.delivery.order.internal.service.OrderOutcomeVerificationTransactionalService;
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
public class ReceiverOrderServiceImpl
        implements ReceiverOrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final OrderMatchingViewResolver matchingViewResolver;
    private final OrderCancellationTransactionalService
            cancellationService;
    private final OrderOutcomeVerificationTransactionalService outcomeVerificationService;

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

        List<Order> content = orders.getContent();

        Map<Long, OrderMatchingView> matchingViews =
                matchingViewResolver.resolveAll(content);

        List<ReceiverOrderSummaryResponse> responses =
                content.stream()
                        .map(order ->
                                orderMapper.toReceiverSummaryResponse(
                                        order,
                                        matchingViews.get(order.getId())
                                )
                        )
                        .toList();

        return PagedData
                .<ReceiverOrderSummaryResponse>builder()
                .page(orders.getNumber())
                .size(orders.getSize())
                .totalElements(orders.getTotalElements())
                .totalPages(orders.getTotalPages())
                .content(responses)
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

        return orderMapper.toReceiverResponse(
                order,
                matchingViewResolver.resolveOne(order.getId())
        );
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

        return orderMapper.toReceiverResponse(
                order,
                matchingViewResolver.resolveOne(order.getId())
        );
    }

    @Override
    public OrderOutcomeVerificationResponse confirmDeliveryReceived(
            Long receiverCustomerId,
            Long orderId
    ) {
        validateReceiverCustomerId(receiverCustomerId);
        validateOrderId(orderId);

        return outcomeVerificationService.confirmDeliveryByReceiver(
                receiverCustomerId,
                orderId
        );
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