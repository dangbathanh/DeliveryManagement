package com.project.order_and_delivery_management.order.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.DeliveryFailureReason;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.AssignedOrderSnapshot;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.order.api.dto.response.OfferOrderPreview;
import com.project.order_and_delivery_management.order.api.event.*;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.mapper.OrderMapper;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderAssignmentServiceImpl
        implements OrderAssignmentService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public AssignmentOrderStateSnapshot
    lockForAssignmentProcessing(Long orderId) {
        validateOrderId(orderId);

        Order order = findOrderForUpdate(orderId);

        return orderMapper.toAssignmentOrderStateSnapshot(
                order
        );
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void assign(
            Long orderId,
            Instant assignedAt
    ) {
        validateOrderId(orderId);

        if (assignedAt == null) {
            throw new IllegalArgumentException(
                    "Order assignment time is required"
            );
        }

        Order order = findOrderForUpdate(orderId);

        if (order.getStatus() == OrderStatus.ASSIGNED) {
            return;
        }

        if (order.getStatus() != OrderStatus.CREATED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_ASSIGNMENT_NOT_ALLOWED
            );
        }

        boolean assigned = order.assign();

        if (!assigned) {
            throw new IllegalStateException(
                    "Eligible Order was not assigned"
            );
        }

        eventPublisher.publishEvent(
                new OrderAssignedEvent(
                        order.getId(),
                        order.getOrderCode(),
                        order.getCustomerId(),
                        order.getReceiverCustomerId(),
                        assignedAt
                )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, OfferOrderPreview> getOfferPreviews(
            Set<Long> orderIds
    ) {
        validateOrderIds(orderIds);

        if (orderIds.isEmpty()) {
            return Map.of();
        }

        List<Order> orders = orderRepository.findAllById(
                orderIds
        );

        if (orders.size() != orderIds.size()) {
            throw new IllegalStateException(
                    "Offer Order preview set is incomplete"
            );
        }

        return orders.stream()
                .map(orderMapper::toOfferOrderPreview)
                .collect(Collectors.toUnmodifiableMap(
                        OfferOrderPreview::orderId,
                        Function.identity()
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public AssignedOrderSnapshot getAssignedOrder(
            Long orderId
    ) {
        validateOrderId(orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        boolean allowed = switch (order.getStatus()) {
            case ASSIGNED, PICKED_UP, IN_DELIVERY, RETURNING -> true;
            default -> false;
        };

        if (!allowed) {
            throw new IllegalStateException(
                    "Active Assignment Order snapshot requested for status "
                            + order.getStatus());
        }

        return orderMapper.toAssignedOrderSnapshot(order);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public AssignmentOrderStateSnapshot
    lockOwnedForMatchingRetry(
            Long orderId,
            Long customerId
    ) {
        validateOrderId(orderId);
        validateCustomerId(customerId);

        Order order = orderRepository
                .findOwnedOrderForUpdate(
                        orderId,
                        customerId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        return orderMapper.toAssignmentOrderStateSnapshot(
                order
        );
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void releaseForReassignment(Long orderId) {
        validateOrderId(orderId);

        Order order = findOrderForUpdate(orderId);

        if (order.getStatus() == OrderStatus.CREATED) {
            return;
        }

        if (order.getStatus() != OrderStatus.ASSIGNED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_ASSIGNMENT_NOT_ALLOWED
            );
        }

        boolean released = order.releaseForReassignment();

        if (!released) {
            throw new IllegalStateException(
                    "ASSIGNED Order was not released for reassignment"
            );
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void markPickedUp(
            Long orderId,
            Instant pickedUpAt
    ) {
        validateOrderId(orderId);

        if (pickedUpAt == null) {
            throw new IllegalArgumentException(
                    "Order pickup time is required"
            );
        }

        Order order = findOrderForUpdate(orderId);

        if (order.getStatus() == OrderStatus.PICKED_UP) {
            return;
        }

        if (order.getStatus() != OrderStatus.ASSIGNED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_PICKUP_NOT_ALLOWED
            );
        }

        if (!order.markPickedUp(pickedUpAt)) {
            throw new IllegalStateException(
                    "ASSIGNED Order was not marked as picked up"
            );
        }

        eventPublisher.publishEvent(
                new OrderPickedUpEvent(
                        order.getId(),
                        order.getOrderCode(),
                        order.getCustomerId(),
                        order.getReceiverCustomerId(),
                        pickedUpAt
                )
        );

    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void startDelivery(
            Long orderId,
            Instant deliveryStartedAt
    ) {
        validateOrderId(orderId);

        if (deliveryStartedAt == null) {
            throw new IllegalArgumentException(
                    "Order delivery start time is required"
            );
        }

        Order order = findOrderForUpdate(orderId);

        if (order.getStatus() == OrderStatus.IN_DELIVERY
                || order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.RETURNING
                || order.getStatus() == OrderStatus.RETURNED) {
            return;
        }

        if (order.getStatus() != OrderStatus.PICKED_UP) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_DELIVERY_START_NOT_ALLOWED
            );
        }

        if (!order.startDelivery(deliveryStartedAt)) {
            throw new IllegalStateException(
                    "PICKED_UP Order was not moved to IN_DELIVERY"
            );
        }

        eventPublisher.publishEvent(
                new OrderDeliveryStartedEvent(
                        order.getId(),
                        order.getOrderCode(),
                        order.getCustomerId(),
                        order.getReceiverCustomerId(),
                        deliveryStartedAt
                )
        );
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public AssignmentOrderStateSnapshot markDelivered(
            Long orderId,
            Instant deliveredAt
    ) {
        validateOrderId(orderId);

        if (deliveredAt == null) {
            throw new IllegalArgumentException(
                    "Order delivery completion time is required"
            );
        }

        Order order = findOrderForUpdate(orderId);

        if (order.getStatus() == OrderStatus.DELIVERED) {
            return orderMapper
                    .toAssignmentOrderStateSnapshot(order);
        }

        if (order.getStatus() != OrderStatus.IN_DELIVERY) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_DELIVERY_COMPLETION_NOT_ALLOWED
            );
        }

        if (!order.markDelivered(deliveredAt)) {
            throw new IllegalStateException(
                    "IN_DELIVERY Order was not marked as delivered"
            );
        }

        eventPublisher.publishEvent(
                new OrderDeliveredEvent(
                        order.getId(),
                        order.getOrderCode(),
                        order.getCustomerId(),
                        order.getReceiverCustomerId(),
                        deliveredAt
                )
        );

        return orderMapper.toAssignmentOrderStateSnapshot(order);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public AssignmentOrderStateSnapshot startReturn(
            Long orderId,
            DeliveryFailureReason reason,
            String note,
            Instant startedAt
    ) {
        validateOrderId(orderId);
        Order order = findOrderForUpdate(orderId);

        boolean allowed = order.getStatus() == OrderStatus.IN_DELIVERY
                || order.getStatus() == OrderStatus.RETURNING
                || order.getStatus() == OrderStatus.RETURNED;

        if (!allowed) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_RETURN_NOT_ALLOWED
            );
        }

        boolean changed = order.startReturn(reason, note, startedAt);

        if (changed) {
            eventPublisher.publishEvent(
                    new OrderReturnStartedEvent(
                            order.getId(),
                            order.getOrderCode(),
                            order.getCustomerId(),
                            order.getReceiverCustomerId(),
                            order.getReturnStartedAt()
                    )
            );
        }

        return orderMapper.toAssignmentOrderStateSnapshot(order);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public AssignmentOrderStateSnapshot markReturned(
            Long orderId,
            Instant returnedAt
    ) {
        validateOrderId(orderId);
        Order order = findOrderForUpdate(orderId);

        if (order.getStatus() != OrderStatus.RETURNING
                && order.getStatus() != OrderStatus.RETURNED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_RETURN_COMPLETION_NOT_ALLOWED
            );
        }

        boolean changed = order.markReturned(returnedAt);

        if (changed) {
            eventPublisher.publishEvent(
                    new OrderReturnedEvent(
                            order.getId(),
                            order.getOrderCode(),
                            order.getCustomerId(),
                            order.getReceiverCustomerId(),
                            order.getReturnedAt()
                    )
            );
        }

        return orderMapper.toAssignmentOrderStateSnapshot(order);
    }

    @Override
    @Transactional(readOnly = true)
    public AssignedOrderSnapshot getCompletedAssignmentOrder(Long orderId) {
        validateOrderId(orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        if (order.getStatus() != OrderStatus.DELIVERED
                && order.getStatus() != OrderStatus.RETURNED) {
            throw new IllegalStateException(
                    "Completed Assignment Order snapshot requested for status "
                            + order.getStatus()
            );
        }

        return orderMapper.toAssignedOrderSnapshot(order);
    }

    private Order findOrderForUpdate(Long orderId) {
        return orderRepository
                .findOrderForUpdate(orderId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));
    }

    private void validateOrderId(Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be greater than zero"
            );
        }
    }

    private void validateOrderIds(Set<Long> orderIds) {
        if (orderIds == null) {
            throw new IllegalArgumentException(
                    "Order IDs must not be null"
            );
        }

        if (orderIds.stream().anyMatch(
                orderId -> orderId == null || orderId <= 0
        )) {
            throw new IllegalArgumentException(
                    "Order IDs must be greater than zero"
            );
        }
    }

    private void validateCustomerId(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero"
            );
        }
    }

}
