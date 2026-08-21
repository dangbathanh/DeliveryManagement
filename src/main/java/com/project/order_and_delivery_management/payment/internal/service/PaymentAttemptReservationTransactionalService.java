package com.project.order_and_delivery_management.payment.internal.service;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.constant.PaymentStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.util.TextNormalizer;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.order_and_delivery_management.order.api.service.OnlinePaymentOrderService;
import com.project.order_and_delivery_management.payment.internal.config.PayosPaymentProperties;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.mapper.PaymentMapper;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentRepository;
import com.project.order_and_delivery_management.user.api.service.CustomerAccountStateQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PaymentAttemptReservationTransactionalService {

    private static final Set<PaymentAttemptStatus>
            NON_TERMINAL_STATUSES = Set.of(
            PaymentAttemptStatus.CREATED,
            PaymentAttemptStatus.PENDING
    );

    private final PayosPaymentProperties properties;
    private final OnlinePaymentOrderService orderService;
    private final CustomerAccountStateQueryService
            customerAccountStateQueryService;
    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final PaymentMapper paymentMapper;


    @Transactional
    public PaymentAttemptReservation reserve(
            Long orderId,
            Long receiverCustomerId,
            String idempotencyKey
    ) {
        validateId(orderId, "Order ID");
        validateId(
                receiverCustomerId,
                "Receiver Customer ID"
        );

        String normalizedIdempotencyKey =
                normalizeIdempotencyKey(idempotencyKey);

        OnlinePaymentOrderSnapshot order =
                orderService.lockForReceiverPayment(
                        orderId,
                        receiverCustomerId
                );

        Payment payment = paymentRepository
                .findByOrderIdForUpdate(orderId)
                .orElse(null);

        if (payment != null) {
            validatePaymentSnapshot(payment, order);

            PaymentAttempt existingAttempt =
                    attemptRepository
                            .findByPaymentIdAndIdempotencyKey(
                                    payment.getId(),
                                    normalizedIdempotencyKey
                            )
                            .orElse(null);

            if (existingAttempt != null) {
                return paymentMapper.toAttemptReservation(
                        order,
                        payment,
                        existingAttempt,
                        true
                );
            }

            if (payment.getStatus() == PaymentStatus.PAID) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        ErrorCode.PAYMENT_ALREADY_PAID
                );
            }

            if (payment.getStatus() != PaymentStatus.PENDING) {
                throw new IllegalStateException(
                        "Stored Payment has invalid status "
                                + payment.getStatus()
                );
            }
        }

        orderService.requireNewPaymentAttemptAllowed(orderId);

        requireActivePayer(receiverCustomerId);

        if (payment == null) {
            payment = createPayment(order);
            payment = paymentRepository.saveAndFlush(payment);
        } else {
            requireNoNonTerminalAttempt(payment.getId());
        }

        PaymentAttempt attempt = createAttempt(
                payment.getId(),
                normalizedIdempotencyKey,
                order
        );

        attempt = attemptRepository.saveAndFlush(attempt);

        return paymentMapper.toAttemptReservation(
                order,
                payment,
                attempt,
                false
        );
    }

    private Payment createPayment(
            OnlinePaymentOrderSnapshot order
    ) {
        validateSnapshotAmounts(order);

        return Payment.builder()
                .orderId(order.orderId())
                .ownerCustomerId(order.ownerCustomerId())
                .payerCustomerId(order.receiverCustomerId())
                .status(PaymentStatus.PENDING)
                .goodsAmount(order.goodsAmount())
                .shippingAmount(order.shippingAmount())
                .totalAmount(order.totalAmount())
                .currency(order.currency())
                .build();
    }

    private PaymentAttempt createAttempt(
            Long paymentId,
            String idempotencyKey,
            OnlinePaymentOrderSnapshot order
    ) {
        return PaymentAttempt.builder()
                .paymentId(paymentId)
                .provider(PaymentProvider.PAYOS)
                .status(PaymentAttemptStatus.CREATED)
                .idempotencyKey(idempotencyKey)
                .expiresAt(resolveCheckoutExpiry(order.paymentDueAt()))
                .build();
    }

    private void requireNoNonTerminalAttempt(Long paymentId) {
        List<PaymentAttempt> attempts =
                attemptRepository
                        .findByPaymentIdAndStatusesForUpdate(
                                paymentId,
                                NON_TERMINAL_STATUSES
                        );

        if (attempts.size() > 1) {
            throw new IllegalStateException(
                    "Payment has multiple non-terminal attempts"
            );
        }

        if (!attempts.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.PAYMENT_ATTEMPT_IN_PROGRESS
            );
        }
    }

    private void requireActivePayer(Long receiverCustomerId) {
        if (!customerAccountStateQueryService.isActive(
                receiverCustomerId
        )) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.PAYMENT_PAYER_ACCOUNT_NOT_ACTIVE
            );
        }
    }

    private void validatePaymentSnapshot(
            Payment payment,
            OnlinePaymentOrderSnapshot order
    ) {
        validateSnapshotAmounts(order);

        boolean matches =
                Objects.equals(
                        payment.getOrderId(),
                        order.orderId()
                )
                        && Objects.equals(
                        payment.getOwnerCustomerId(),
                        order.ownerCustomerId()
                )
                        && Objects.equals(
                        payment.getPayerCustomerId(),
                        order.receiverCustomerId()
                )
                        && Objects.equals(
                        payment.getGoodsAmount(),
                        order.goodsAmount()
                )
                        && Objects.equals(
                        payment.getShippingAmount(),
                        order.shippingAmount()
                )
                        && Objects.equals(
                        payment.getTotalAmount(),
                        order.totalAmount()
                )
                        && Objects.equals(
                        payment.getCurrency(),
                        order.currency()
                );

        if (!matches) {
            throw new IllegalStateException(
                    "Payment snapshot does not match Order"
            );
        }
    }

    private void validateSnapshotAmounts(
            OnlinePaymentOrderSnapshot order
    ) {
        if (order.goodsAmount() == null
                || order.shippingAmount() == null
                || order.totalAmount() == null
                || order.currency() == null
                || order.paymentDueAt() == null) {
            throw new IllegalStateException(
                    "Order payment snapshot is incomplete"
            );
        }

        long expectedTotal = Math.addExact(
                order.goodsAmount(),
                order.shippingAmount()
        );

        if (order.totalAmount() != expectedTotal) {
            throw new IllegalStateException(
                    "Order payment total is inconsistent"
            );
        }
    }
    private Instant resolveCheckoutExpiry(Instant paymentDueAt) {
        Instant now = Instant.now();
        Instant providerExpiry =
                now.plus(properties.getCheckoutTtl());

        Instant expiresAt =
                providerExpiry.isBefore(paymentDueAt)
                        ? providerExpiry
                        : paymentDueAt;

        if (!expiresAt.isAfter(now)) {
            throw new IllegalStateException(
                    "Payment checkout has already expired"
            );
        }

        return expiresAt;
    }

    private String normalizeIdempotencyKey(String key) {
        String normalized = TextNormalizer.trimToNull(key);

        if (normalized == null
                || normalized.length()
                > BaseConstant.PAYMENT_IDEMPOTENCY_KEY_MAX_LENGTH) {
            throw invalidIdempotencyKey();
        }

        return normalized;
    }

    private BusinessException invalidIdempotencyKey() {
        return new BusinessException(
                HttpStatus.BAD_REQUEST,
                ErrorCode.PAYMENT_IDEMPOTENCY_KEY_INVALID
        );
    }

    private void validateId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }
}