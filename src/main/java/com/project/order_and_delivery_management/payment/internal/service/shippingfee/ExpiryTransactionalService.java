package com.project.order_and_delivery_management.payment.internal.service.shippingfee;

import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentStatus;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.order_and_delivery_management.order.api.service.OnlinePaymentOrderService;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ExpiryTransactionalService {

    private static final Set<PaymentAttemptStatus>
            NON_TERMINAL_STATUSES = Set.of(
            PaymentAttemptStatus.CREATED,
            PaymentAttemptStatus.PENDING
    );

    private final OnlinePaymentOrderService orderService;
    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;

    @Transactional
    public boolean expireIfEligible(
            Long orderId,
            Instant candidatePaymentDueAt,
            Instant cutoff
    ) {
        validateInput(
                orderId,
                candidatePaymentDueAt,
                cutoff
        );

        /*
         * Lock bắt buộc theo thứ tự:
         * Order -> Payment -> PaymentAttempt.
         */
        OnlinePaymentOrderSnapshot order =
                orderService.lockForPaymentProcessing(orderId);

        if (!Objects.equals(
                order.paymentDueAt(),
                candidatePaymentDueAt
        )) {
            throw new IllegalStateException(
                    "Order payment deadline changed"
            );
        }

        Payment payment = paymentRepository
                .findByOrderIdForUpdate(orderId)
                .orElse(null);

        if (payment == null) {
            return orderService.expireOnlinePayment(
                    orderId,
                    cutoff
            );
        }

        if (payment.getStatus() == PaymentStatus.PAID) {
            return false;
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Persisted Payment has unsupported status "
                            + payment.getStatus()
            );
        }

        List<PaymentAttempt> nonTerminalAttempts =
                attemptRepository
                        .findByPaymentIdAndStatusesForUpdate(
                                payment.getId(),
                                NON_TERMINAL_STATUSES
                        );

        if (nonTerminalAttempts.size() > 1) {
            throw new IllegalStateException(
                    "Payment has multiple non-terminal attempts"
            );
        }

        if (!nonTerminalAttempts.isEmpty()) {
            return false;
        }

        return orderService.expireOnlinePayment(
                orderId,
                cutoff
        );
    }

    private void validateInput(
            Long orderId,
            Instant candidatePaymentDueAt,
            Instant cutoff
    ) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be greater than zero"
            );
        }

        if (candidatePaymentDueAt == null
                || cutoff == null) {
            throw new IllegalArgumentException(
                    "Order payment expiry times are required"
            );
        }

        if (candidatePaymentDueAt.isAfter(cutoff)) {
            throw new IllegalArgumentException(
                    "Order payment expiry candidate is not due"
            );
        }
    }
}