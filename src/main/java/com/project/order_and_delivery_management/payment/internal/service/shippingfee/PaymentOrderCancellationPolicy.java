package com.project.order_and_delivery_management.payment.internal.service.shippingfee;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.service.OrderCancellationPolicy;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PaymentOrderCancellationPolicy
        implements OrderCancellationPolicy {

    private static final Set<PaymentAttemptStatus>
            NON_TERMINAL_STATUSES = Set.of(
            PaymentAttemptStatus.CREATED,
            PaymentAttemptStatus.PENDING
    );

    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;

    @Value("${refund.enabled:false}")
    private boolean refundEnabled;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void requireCancellationAllowed(Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be greater than zero"
            );
        }

        Payment payment = paymentRepository
                .findByOrderIdForUpdate(orderId)
                .orElse(null);

        /*
         * Payment được tạo lazy. Không có Payment nghĩa là chưa
         * từng tạo attempt và không có kết quả provider bất định.
         */
        if (payment == null) {
            return;
        }

        if (payment.getStatus() == PaymentStatus.PAID) {
            requirePaidCancellationEnabled();
            return;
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
            throw cancellationNotAllowed();
        }
    }

    private void requirePaidCancellationEnabled() {
        if (!refundEnabled) {
            throw cancellationNotAllowed();
        }
    }

    private BusinessException cancellationNotAllowed() {
        return new BusinessException(
                HttpStatus.CONFLICT,
                ErrorCode.ORDER_CANCELLATION_NOT_ALLOWED
        );
    }
}