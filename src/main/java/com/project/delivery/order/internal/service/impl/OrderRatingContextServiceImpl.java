package com.project.delivery.order.internal.service.impl;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.OrderRatingContext;
import com.project.delivery.order.api.service.OrderRatingContextService;
import com.project.delivery.order.internal.entity.Order;
import com.project.delivery.order.internal.mapper.OrderRatingContextMapper;
import com.project.delivery.order.internal.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderRatingContextServiceImpl
        implements OrderRatingContextService {

    private final OrderRepository orderRepository;
    private final OrderRatingContextMapper orderRatingContextMapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public OrderRatingContext lockOwnedOrder(
            Long customerId,
            Long orderId
    ) {
        validateInput(customerId, orderId);

        Order order = orderRepository
                .findOwnedOrderForUpdate(orderId, customerId)
                .orElseThrow(this::orderNotFound);

        return orderRatingContextMapper.toContext(order);
    }

    @Override
    @Transactional(
            propagation = Propagation.MANDATORY,
            readOnly = true
    )
    public OrderRatingContext getOwnedOrder(
            Long customerId,
            Long orderId
    ) {
        validateInput(customerId, orderId);

        Order order = orderRepository
                .findByIdAndCustomerId(orderId, customerId)
                .orElseThrow(this::orderNotFound);

        return orderRatingContextMapper.toContext(order);
    }

    private BusinessException orderNotFound() {
        return new BusinessException(
                HttpStatus.NOT_FOUND,
                ErrorCode.ORDER_NOT_FOUND
        );
    }

    private void validateInput(
            Long customerId,
            Long orderId
    ) {
        if (customerId == null || customerId <= 0
                || orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID and Order ID must be greater than zero"
            );
        }
    }
}