package com.project.order_and_delivery_management.order.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.DeliveryTrackingOrderContext;
import com.project.order_and_delivery_management.order.api.service.OrderDeliveryTrackingAccessService;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.mapper.OrderDeliveryTrackingMapper;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderDeliveryTrackingAccessServiceImpl
        implements OrderDeliveryTrackingAccessService {

    private final OrderRepository orderRepository;
    private final OrderDeliveryTrackingMapper trackingMapper;

    @Override
    @Transactional(readOnly = true)
    public DeliveryTrackingOrderContext getForAssignment(Long orderId) {
        validateId(orderId, "Order ID");

        return orderRepository.findById(orderId)
                .map(trackingMapper::toContext)
                .orElseThrow(this::notFound);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryTrackingOrderContext requireOwned(
            Long orderId,
            Long customerId
    ) {
        validateId(orderId, "Order ID");
        validateId(customerId, "Customer ID");

        return orderRepository
                .findByIdAndCustomerId(orderId, customerId)
                .map(trackingMapper::toContext)
                .orElseThrow(this::notFound);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryTrackingOrderContext requireReceived(
            Long orderId,
            Long receiverCustomerId
    ) {
        validateId(orderId, "Order ID");
        validateId(receiverCustomerId, "Receiver Customer ID");

        return orderRepository
                .findByIdAndReceiverCustomerId(
                        orderId,
                        receiverCustomerId
                )
                .map(trackingMapper::toContext)
                .orElseThrow(this::notFound);
    }

    private BusinessException notFound() {
        return new BusinessException(
                HttpStatus.NOT_FOUND,
                ErrorCode.ORDER_NOT_FOUND
        );
    }

    private void validateId(Long id, String name) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    name + " must be greater than zero"
            );
        }
    }
}