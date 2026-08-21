package com.project.order_and_delivery_management.payment.internal.service;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.constant.PaymentStatus;
import com.project.order_and_delivery_management.core.exception.PaymentProviderException;
import com.project.order_and_delivery_management.core.util.TextNormalizer;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.order_and_delivery_management.order.api.service.OnlinePaymentOrderService;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.mapper.PaymentMapper;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationAction;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationCommand;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PaymentReconciliationTransactionalService {

    private final OnlinePaymentOrderService orderService;
    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final PaymentMapper paymentMapper;

    @Transactional
    public PaymentAttemptReservation apply(
            PaymentAttemptReservation reservation,
            PaymentReconciliationCommand command
    ) {
        Objects.requireNonNull(
                reservation,
                "Payment attempt reservation is required"
        );
        Objects.requireNonNull(
                command,
                "Payment reconciliation command is required"
        );

        validateCommand(command);

        LockedState state = lockAndValidate(reservation);
        PaymentAttempt attempt = state.attempt();

        if (attempt.getStatus() == PaymentAttemptStatus.SUCCEEDED) {
            validateExistingSuccess(state.payment(), attempt, command);
            return toReservation(state);
        }

        /*
         * Success đã được provider xác nhận vẫn phải được ghi nhận,
         * kể cả local attempt trước đó đã FAILED hoặc EXPIRED.
         */
        if (command.action() == PaymentReconciliationAction.SUCCEED) {
            ensureProviderCheckout(attempt, command);
            applySuccess(state, command);
            return toReservation(state);
        }

        /*
         * FAILED/EXPIRED là kết quả local terminal. Query non-terminal
         * sau đó là trạng thái mâu thuẫn và không được tự mở lại attempt.
         */
        if (!attempt.isNonTerminal()) {
            if (command.action()
                    == PaymentReconciliationAction.KEEP_OPEN) {
                throw uncertainLocalState(
                        "Provider reports an open payment"
                                + " for a terminal local attempt"
                );
            }

            return toReservation(state);
        }

        ensureProviderCheckout(attempt, command);

        Instant completedAt = Instant.now();

        switch (command.action()) {
            case KEEP_OPEN -> {
                // CREATED đã được chuyển thành PENDING ở trên.
            }

            case FAIL -> attempt.markFailed(
                    command.providerStatus(),
                    command.providerMessage(),
                    completedAt
            );

            case EXPIRE -> attempt.markExpired(
                    command.providerStatus(),
                    command.providerMessage(),
                    completedAt
            );

            case CANCEL -> applyCancellation(
                    attempt,
                    command,
                    completedAt
            );

            case SUCCEED -> throw new IllegalStateException(
                    "Success command was not handled"
            );
        }

        expireOrderIfPaymentDue(
                state,
                command.action(),
                completedAt
        );

        return toReservation(state);
    }

    private void expireOrderIfPaymentDue(
            LockedState state,
            PaymentReconciliationAction action,
            Instant completedAt
    ) {
        boolean terminalNonPaid =
                action == PaymentReconciliationAction.FAIL
                        || action == PaymentReconciliationAction.EXPIRE
                        || action == PaymentReconciliationAction.CANCEL;

        if (!terminalNonPaid
                || completedAt.isBefore(
                state.order().paymentDueAt()
        )) {
            return;
        }

        orderService.expireOnlinePayment(
                state.order().orderId(),
                completedAt
        );
    }

    private void applySuccess(
            LockedState state,
            PaymentReconciliationCommand command
    ) {
        PaymentAttempt attempt = state.attempt();

        attempt.markSucceeded(
                command.providerTransactionId(),
                command.providerStatus(),
                command.paidAt()
        );

        boolean firstSuccessfulPayment =
                state.payment().markPaid(command.paidAt());

        if (firstSuccessfulPayment) {
            orderService.confirmOnlinePayment(
                    state.order().orderId()
            );
        }
    }

    private void applyCancellation(
            PaymentAttempt attempt,
            PaymentReconciliationCommand command,
            Instant completedAt
    ) {
        boolean deadlineReached =
                !attempt.getExpiresAt().isAfter(completedAt);

        if (deadlineReached) {
            attempt.markExpired(
                    command.providerStatus(),
                    command.providerMessage(),
                    completedAt
            );
            return;
        }

        attempt.markFailed(
                command.providerStatus(),
                command.providerMessage(),
                completedAt
        );
    }

    private void ensureProviderCheckout(
            PaymentAttempt attempt,
            PaymentReconciliationCommand command
    ) {
        if (attempt.getStatus() == PaymentAttemptStatus.CREATED) {
            attempt.markPending(
                    command.providerPaymentLinkId(),
                    command.checkoutUrl(),
                    attempt.getExpiresAt()
            );
            return;
        }

        requireStoredProviderCheckout(attempt, command);
    }

    private void requireStoredProviderCheckout(
            PaymentAttempt attempt,
            PaymentReconciliationCommand command
    ) {
        boolean matches =
                Objects.equals(
                        attempt.getProviderPaymentLinkId(),
                        command.providerPaymentLinkId()
                )
                        && attempt.getCheckoutUrl() != null
                        && !attempt.getCheckoutUrl().isBlank();

        if (!matches) {
            throw uncertainLocalState(
                    "Reconciliation provider checkout"
                            + " conflicts with stored attempt"
            );
        }
    }

    private void validateExistingSuccess(
            Payment payment,
            PaymentAttempt attempt,
            PaymentReconciliationCommand command
    ) {
        boolean matches =
                command.action()
                        == PaymentReconciliationAction.SUCCEED
                        && payment.getStatus() == PaymentStatus.PAID
                        && Objects.equals(
                        attempt.getProviderPaymentLinkId(),
                        command.providerPaymentLinkId()
                )
                        && Objects.equals(
                        attempt.getProviderTransactionId(),
                        command.providerTransactionId()
                );

        if (!matches) {
            throw uncertainLocalState(
                    "Reconciliation conflicts"
                            + " with successful local payment"
            );
        }
    }

    private LockedState lockAndValidate(
            PaymentAttemptReservation reservation
    ) {
        /*
         * Lock bắt buộc theo thứ tự:
         * Order -> Payment -> PaymentAttempt.
         */
        OnlinePaymentOrderSnapshot order =
                orderService.lockForPaymentProcessing(
                        reservation.orderId()
                );

        Payment payment = paymentRepository
                .findPaymentForUpdate(reservation.paymentId())
                .orElseThrow(() -> new IllegalStateException(
                        "Reconciliation Payment does not exist"
                ));

        PaymentAttempt attempt = attemptRepository
                .findAttemptForUpdate(reservation.attemptId())
                .orElseThrow(() -> new IllegalStateException(
                        "Reconciliation Payment Attempt does not exist"
                ));

        validateStoredState(
                reservation,
                order,
                payment,
                attempt
        );

        return new LockedState(order, payment, attempt);
    }

    private void validateStoredState(
            PaymentAttemptReservation reservation,
            OnlinePaymentOrderSnapshot order,
            Payment payment,
            PaymentAttempt attempt
    ) {
        boolean paymentMatches =
                Objects.equals(
                        payment.getId(),
                        reservation.paymentId()
                )
                        && Objects.equals(
                        payment.getOrderId(),
                        reservation.orderId()
                )
                        && Objects.equals(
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
                        payment.getTotalAmount(),
                        reservation.totalAmount()
                )
                        && Objects.equals(
                        payment.getCurrency(),
                        order.currency()
                )
                        && Objects.equals(
                        payment.getCurrency(),
                        reservation.currency()
                )
                        && BaseConstant.VND_CURRENCY.equals(
                        payment.getCurrency()
                )
                        && (payment.getStatus()
                        == PaymentStatus.PENDING
                        || payment.getStatus()
                        == PaymentStatus.PAID);

        if (!paymentMatches) {
            throw new IllegalStateException(
                    "Reconciliation Payment"
                            + " does not match Order snapshot"
            );
        }

        boolean attemptMatches =
                reservation.provider() == PaymentProvider.PAYOS
                        && attempt.getProvider()
                        == PaymentProvider.PAYOS
                        && Objects.equals(
                        attempt.getId(),
                        reservation.attemptId()
                )
                        && Objects.equals(
                        attempt.getPaymentId(),
                        payment.getId()
                )
                        && Objects.equals(
                        attempt.getExpiresAt(),
                        reservation.expiresAt()
                );

        if (!attemptMatches) {
            throw new IllegalStateException(
                    "Reconciliation Payment Attempt"
                            + " does not match reservation"
            );
        }
    }

    private void validateCommand(
            PaymentReconciliationCommand command
    ) {
        String paymentLinkId = TextNormalizer.trimToNull(
                command.providerPaymentLinkId()
        );

        String checkoutUrl = TextNormalizer.trimToNull(
                command.checkoutUrl()
        );

        String providerStatus = TextNormalizer.trimToNull(
                command.providerStatus()
        );

        boolean commonFieldsValid =
                command.action() != null
                        && paymentLinkId != null
                        && paymentLinkId.length() <= 64
                        && checkoutUrl != null
                        && providerStatus != null
                        && providerStatus.length() <= 20;

        if (!commonFieldsValid
                || !statusMatchesAction(
                command.action(),
                providerStatus
        )) {
            throw new IllegalArgumentException(
                    "Payment reconciliation command is invalid"
            );
        }

        String transactionId = TextNormalizer.trimToNull(
                command.providerTransactionId()
        );

        boolean successFieldsValid =
                command.action()
                        == PaymentReconciliationAction.SUCCEED
                        ? transactionId != null
                        && transactionId.length() <= 100
                        && command.paidAt() != null
                        : transactionId == null
                        && command.paidAt() == null;

        if (!successFieldsValid) {
            throw new IllegalArgumentException(
                    "Payment reconciliation success data is invalid"
            );
        }
    }

    private boolean statusMatchesAction(
            PaymentReconciliationAction action,
            String providerStatus
    ) {
        return switch (action) {
            case KEEP_OPEN ->
                    "PENDING".equals(providerStatus)
                            || "PROCESSING".equals(providerStatus)
                            || "UNDERPAID".equals(providerStatus);

            case SUCCEED ->
                    "PAID".equals(providerStatus);

            case FAIL ->
                    "FAILED".equals(providerStatus);

            case EXPIRE ->
                    "EXPIRED".equals(providerStatus);

            case CANCEL ->
                    "CANCELLED".equals(providerStatus);
        };
    }

    private PaymentAttemptReservation toReservation(
            LockedState state
    ) {
        return paymentMapper.toAttemptReservation(
                state.order(),
                state.payment(),
                state.attempt(),
                true
        );
    }

    private PaymentProviderException uncertainLocalState(
            String message
    ) {
        return new PaymentProviderException(
                message,
                true
        );
    }

    private record LockedState(
            OnlinePaymentOrderSnapshot order,
            Payment payment,
            PaymentAttempt attempt
    ) {
    }
}