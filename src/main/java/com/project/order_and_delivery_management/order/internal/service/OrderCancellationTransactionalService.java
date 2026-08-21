package com.project.order_and_delivery_management.order.internal.service;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderCancelledBy;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.service.OrderCancellationPolicy;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import com.project.order_and_delivery_management.voucher.api.service.VoucherRedemptionService;
import lombok.RequiredArgsConstructor;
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

        releaseVoucher(order);
        orderRepository.flush();
        return true;
    }

    private Order cancel(
            Order order,
            OrderCancelledBy cancelledBy,
            Long actorCustomerId,
            String reason
    ) {
        requireCancellationAllowed(order.getId());

        boolean cancelled = order.cancel(
                cancelledBy,
                actorCustomerId,
                reason,
                Instant.now()
        );

        if (!cancelled) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_CANCELLATION_NOT_ALLOWED
            );
        }

        releaseVoucher(order);

        orderRepository.flush();
        return order;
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


}