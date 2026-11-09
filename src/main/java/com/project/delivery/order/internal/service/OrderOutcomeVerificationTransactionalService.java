package com.project.delivery.order.internal.service;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.OrderOutcomeVerificationResponse;
import com.project.delivery.order.internal.entity.Order;
import com.project.delivery.order.internal.mapper.OrderMapper;
import com.project.delivery.order.internal.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class OrderOutcomeVerificationTransactionalService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;

    @Transactional
    public OrderOutcomeVerificationResponse confirmDeliveryByReceiver(
            Long receiverCustomerId,
            Long orderId
    ) {
        Order order = orderRepository
                .findReceivedOrderForUpdate(
                        orderId,
                        receiverCustomerId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        return confirmDelivery(order, receiverCustomerId);
    }

    @Transactional
    public OrderOutcomeVerificationResponse confirmDeliveryByOwner(
            Long customerId,
            Long orderId
    ) {
        Order order = findOwnedOrderForUpdate(orderId, customerId);

        if (order.getReceiverCustomerId() != null) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_DELIVERY_VERIFICATION_NOT_ALLOWED
            );
        }

        return confirmDelivery(order, customerId);
    }

    @Transactional
    public OrderOutcomeVerificationResponse confirmReturnByOwner(
            Long customerId,
            Long orderId
    ) {
        Order order = findOwnedOrderForUpdate(orderId, customerId);

        if (order.getStatus() != OrderStatus.RETURNED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_RETURN_VERIFICATION_NOT_ALLOWED
            );
        }

        order.confirmReturnReceived(
                customerId,
                now()
        );

        orderRepository.flush();
        return orderMapper.toOutcomeVerificationResponse(order);
    }

    private OrderOutcomeVerificationResponse confirmDelivery(
            Order order,
            Long verifierCustomerId
    ) {
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_DELIVERY_VERIFICATION_NOT_ALLOWED
            );
        }

        order.confirmDeliveryReceived(
                verifierCustomerId,
                now()
        );

        orderRepository.flush();
        return orderMapper.toOutcomeVerificationResponse(order);
    }

    private Order findOwnedOrderForUpdate(
            Long orderId,
            Long customerId
    ) {
        return orderRepository
                .findOwnedOrderForUpdate(orderId, customerId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));
    }

    private Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}