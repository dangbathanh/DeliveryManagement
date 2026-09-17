package com.project.order_and_delivery_management.order.internal.service;

import com.project.order_and_delivery_management.cod.api.service.CodReceivableService;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderCancelledBy;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.event.OrderCancelledEvent;
import com.project.order_and_delivery_management.order.api.service.OrderCancellationParticipant;
import com.project.order_and_delivery_management.order.api.service.OrderCancellationPolicy;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import com.project.order_and_delivery_management.voucher.api.service.VoucherRedemptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderCancellationTransactionalService {

    private final OrderRepository orderRepository;
    private final VoucherRedemptionService voucherRedemptionService;
    private final List<OrderCancellationPolicy> cancellationPolicies;
    private final List<OrderCancellationParticipant>
            cancellationParticipants;
    private final CodReceivableService codReceivableService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Order cancelOwnedOrder(
            Long customerId,
            Long orderId,
            String reason
    ) {
        Order order = orderRepository
                .findOwnedOrderForUpdate(orderId, customerId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        return cancel(
                order,
                OrderCancelledBy.ORDER_OWNER,
                customerId,
                reason
        );
    }

    @Transactional
    public Order cancelReceivedOrder(
            Long receiverCustomerId,
            Long orderId,
            String reason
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

        return cancel(
                order,
                OrderCancelledBy.RECEIVER,
                receiverCustomerId,
                reason
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean expireOnlinePayment(
            Long orderId,
            Instant expiredAt
    ) {
        Order order = orderRepository
                .findOrderForUpdate(orderId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        boolean expired = order.expireOnlinePayment(expiredAt);

        if (!expired) {
            return false;
        }

        codReceivableService.cancelForOrder(
                order.getId(),
                expiredAt
        );

        releaseVoucher(order);
        orderRepository.flush();
        publishCancellationEvent(order, expiredAt);
        return true;
    }

    private Order cancel(
            Order order,
            OrderCancelledBy cancelledBy,
            Long actorCustomerId,
            String reason
    ) {
        requireCancellationAllowed(order.getId());

        Instant cancelledAt = Instant.now();

        boolean cancelled = order.cancel(
                cancelledBy,
                actorCustomerId,
                reason,
                cancelledAt
        );

        if (!cancelled) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_CANCELLATION_NOT_ALLOWED
            );
        }

        participateInCancellation(
                order.getId(),
                cancelledAt
        );

        cancelCodReceivable(
                order,
                cancelledAt
        );

        releaseVoucher(order);

        orderRepository.flush();
        publishCancellationEvent(order, cancelledAt);
        return order;
    }

    private void publishCancellationEvent(
            Order order,
            Instant occurredAt
    ) {
        eventPublisher.publishEvent(
                new OrderCancelledEvent(
                        order.getId(),
                        order.getOrderCode(),
                        order.getCustomerId(),
                        order.getReceiverCustomerId(),
                        order.getCancelledBy(),
                        occurredAt
                )
        );
    }

    private void cancelCodReceivable(
            Order order,
            Instant cancelledAt
    ) {
        codReceivableService.cancelForOrder(
                order.getId(),
                cancelledAt
        );
    }

    private void releaseVoucher(Order order) {
        if (order.getVoucherId() == null) {
            return;
        }

        voucherRedemptionService.releaseByOrderId(
                order.getId(),
                order.getCustomerId()
        );
    }

    private void requireCancellationAllowed(Long orderId) {
        for (OrderCancellationPolicy policy
                : cancellationPolicies) {
            policy.requireCancellationAllowed(orderId);
        }
    }

    private void participateInCancellation(
            Long orderId,
            Instant cancelledAt
    ) {
        for (OrderCancellationParticipant participant
                : cancellationParticipants) {
            participant.participateInCancellation(
                    orderId,
                    cancelledAt
            );
        }
    }


}