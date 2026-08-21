package com.project.order_and_delivery_management.order.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderPaymentMethod;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentExpiryCandidate;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.order_and_delivery_management.order.api.service.OnlinePaymentOrderService;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.mapper.OrderMapper;
import com.project.order_and_delivery_management.order.internal.repository.OnlinePaymentExpiryCandidateProjection;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import com.project.order_and_delivery_management.order.internal.service.OrderCancellationTransactionalService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OnlinePaymentOrderServiceImpl
        implements OnlinePaymentOrderService {

    private final OrderRepository orderRepository;
    private final OrderCancellationTransactionalService
            cancellationService;
    private final OrderMapper orderMapper;



    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public OnlinePaymentOrderSnapshot lockForReceiverPayment(
            Long orderId,
            Long receiverCustomerId
    ) {
        validateId(orderId, "Order ID");
        validateId(receiverCustomerId, "Receiver Customer ID");

        Order order = orderRepository
                .findReceivedOrderForUpdate(
                        orderId,
                        receiverCustomerId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        validateOnlinePaymentSnapshot(order);

        return orderMapper.toOnlinePaymentSnapshot(order);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void requireNewPaymentAttemptAllowed(Long orderId) {
        validateId(orderId, "Order ID");

        Order order = findOrderForUpdate(orderId);

        validateOnlinePaymentSnapshot(order);

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_ONLINE_PAYMENT_NOT_ALLOWED
            );
        }

        if (!Instant.now().isBefore(order.getPaymentDueAt())) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_PAYMENT_WINDOW_EXPIRED
            );
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public OnlinePaymentOrderSnapshot lockForPaymentProcessing(
            Long orderId
    ) {
        validateId(orderId, "Order ID");

        Order order = findOrderForUpdate(orderId);

        validateOnlinePaymentSnapshot(order);

        return orderMapper.toOnlinePaymentSnapshot(order);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void confirmOnlinePayment(Long orderId) {
        validateId(orderId, "Order ID");

        Order order = findOrderForUpdate(orderId);

        order.confirmOnlinePayment();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean expireOnlinePayment(
            Long orderId,
            Instant expiredAt
    ) {
        validateId(orderId, "Order ID");

        if (expiredAt == null) {
            throw new IllegalArgumentException(
                    "Payment expiry time is required"
            );
        }

        return cancellationService.expireOnlinePayment(
                orderId,
                expiredAt
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<OnlinePaymentExpiryCandidate>
    findDueOnlinePaymentExpiryCandidatesAfter(
            Instant cutoff,
            Instant cursorPaymentDueAt,
            Long cursorOrderId,
            int limit
    ) {
        validateExpiryCandidateQuery(
                cutoff,
                cursorPaymentDueAt,
                cursorOrderId,
                limit
        );

        List<OnlinePaymentExpiryCandidateProjection> candidates =
                orderRepository
                        .findDueOnlinePaymentExpiryCandidatesAfter(
                                OrderStatus.PENDING_PAYMENT,
                                cutoff,
                                cursorPaymentDueAt,
                                cursorOrderId,
                                PageRequest.of(0, limit)
                        );

        return candidates.stream()
                .map(candidate ->
                        new OnlinePaymentExpiryCandidate(
                                candidate.getOrderId(),
                                candidate.getPaymentDueAt()
                        )
                )
                .toList();
    }

    @Override
    @Transactional(
            propagation = Propagation.MANDATORY,
            readOnly = true
    )
    public OnlinePaymentOrderSnapshot getForReceiverPayment(
            Long orderId,
            Long receiverCustomerId
    ) {
        validateId(orderId, "Order ID");
        validateId(receiverCustomerId, "Receiver Customer ID");

        Order order = orderRepository
                .findByIdAndReceiverCustomerId(
                        orderId,
                        receiverCustomerId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        validateOnlinePaymentSnapshot(order);

        return orderMapper.toOnlinePaymentSnapshot(order);
    }

    private Order findOrderForUpdate(Long orderId) {
        return orderRepository
                .findOrderForUpdate(orderId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));
    }

    private void validateOnlinePaymentSnapshot(Order order) {
        if (order.getPaymentMethod()
                != OrderPaymentMethod.ONLINE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_ONLINE_PAYMENT_NOT_ALLOWED
            );
        }

        if (order.getPaymentDueAt() == null
                || order.getGoodsCollectionAmount() == null
                || order.getPayableShippingFee() == null
                || order.getPricingCurrency() == null) {
            throw new IllegalStateException(
                    "ONLINE Order payment snapshot is incomplete"
            );
        }
    }

    private void validateId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }

    private void validateExpiryCandidateQuery(
            Instant cutoff,
            Instant cursorPaymentDueAt,
            Long cursorOrderId,
            int limit
    ) {
        if (cutoff == null
                || cursorPaymentDueAt == null
                || cursorOrderId == null
                || cursorOrderId < 0
                || limit <= 0) {
            throw new IllegalArgumentException(
                    "Online payment expiry candidate query is invalid"
            );
        }
    }

}