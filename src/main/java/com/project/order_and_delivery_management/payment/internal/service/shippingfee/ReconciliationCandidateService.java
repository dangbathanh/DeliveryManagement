package com.project.order_and_delivery_management.payment.internal.service.shippingfee;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.constant.PaymentStatus;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.order_and_delivery_management.order.api.service.OnlinePaymentOrderService;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.mapper.PaymentMapper;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRoutingProjection;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

@Service("shippingFeeReconciliationCandidateService")
@RequiredArgsConstructor
public class ReconciliationCandidateService {

    private final OnlinePaymentOrderService orderService;
    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final PaymentMapper paymentMapper;

    @Transactional
    public Optional<PaymentAttemptReservation> prepare(
            Long attemptId,
            Instant cutoff
    ) {
        validateInput(attemptId, cutoff);

        PaymentAttemptRoutingProjection routing =
                attemptRepository
                        .findRoutingByAttemptId(attemptId)
                        .orElse(null);

        /*
         * Candidate có thể đã bị loại bỏ trước khi scheduler xử lý.
         */
        if (routing == null) {
            return Optional.empty();
        }

        if (!isShippingFeeRouting(routing)) {
            throw new IllegalStateException(
                    "Reconciliation candidate is not a Shipping Fee Payment"
            );
        }

        /*
         * Lock đúng thứ tự:
         * Order -> Payment -> PaymentAttempt.
         */
        OnlinePaymentOrderSnapshot order =
                orderService.lockForPaymentProcessing(
                        routing.getOrderId()
                );

        Payment payment = paymentRepository
                .findPaymentForUpdate(routing.getPaymentId())
                .orElseThrow(() -> new IllegalStateException(
                        "Reconciliation candidate Payment does not exist"
                ));

        PaymentAttempt attempt = attemptRepository
                .findAttemptForUpdate(routing.getAttemptId())
                .orElseThrow(() -> new IllegalStateException(
                        "Reconciliation candidate Attempt does not exist"
                ));

        validateRouting(
                routing,
                order,
                payment,
                attempt
        );

        /*
         * Webhook hoặc request khác có thể đã xử lý candidate
         * sau query batch nhưng trước khi lấy lock.
         */
        if (!attempt.isNonTerminal()
                || attempt.getExpiresAt().isAfter(cutoff)) {
            return Optional.empty();
        }

        validateFinancialSnapshot(order, payment, attempt);

        return Optional.of(
                paymentMapper.toAttemptReservation(
                        order,
                        payment,
                        attempt,
                        true
                )
        );
    }

    private void validateRouting(
            PaymentAttemptRoutingProjection routing,
            OnlinePaymentOrderSnapshot order,
            Payment payment,
            PaymentAttempt attempt
    ) {
        boolean matches =
                Objects.equals(
                        routing.getOrderId(),
                        order.orderId()
                )
                        && Objects.equals(
                        routing.getPaymentId(),
                        payment.getId()
                )
                        && Objects.equals(
                        routing.getAttemptId(),
                        attempt.getId()
                )
                        && Objects.equals(
                        payment.getOrderId(),
                        order.orderId()
                )
                        && Objects.equals(
                        attempt.getPaymentId(),
                        payment.getId()
                )
                        && attempt.getWalletTopUpId() == null
                ;

        if (!matches) {
            throw new IllegalStateException(
                    "Reconciliation candidate routing is inconsistent"
            );
        }
    }

    private void validateFinancialSnapshot(
            OnlinePaymentOrderSnapshot order,
            Payment payment,
            PaymentAttempt attempt
    ) {
        boolean matches =
                Objects.equals(
                        payment.getPayerCustomerId(),
                        order.payerCustomerId()
                )
                        && Objects.equals(
                        payment.getShippingFeeAmount(),
                        order.shippingFeeAmount()
                )
                        && Objects.equals(
                        payment.getCurrency(),
                        order.currency()
                )
                        && BaseConstant.VND_CURRENCY.equals(
                        payment.getCurrency()
                )
                        && attempt.getProvider()
                        == PaymentProvider.PAYOS
                        && (payment.getStatus()
                        == PaymentStatus.PENDING
                        || payment.getStatus()
                        == PaymentStatus.PAID);

        if (!matches) {
            throw new IllegalStateException(
                    "Reconciliation candidate snapshot is inconsistent"
            );
        }
    }

    private void validateInput(
            Long attemptId,
            Instant cutoff
    ) {
        if (attemptId == null || attemptId <= 0) {
            throw new IllegalArgumentException(
                    "Payment Attempt ID must be greater than zero"
            );
        }

        if (cutoff == null) {
            throw new IllegalArgumentException(
                    "Reconciliation cutoff is required"
            );
        }
    }

    private boolean isShippingFeeRouting(
            PaymentAttemptRoutingProjection routing
    ) {
        return routing.getOrderId() != null
                && routing.getPaymentId() != null
                && routing.getWalletTopUpId() == null;
    }

}