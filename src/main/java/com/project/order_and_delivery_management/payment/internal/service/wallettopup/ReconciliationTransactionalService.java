package com.project.order_and_delivery_management.payment.internal.service.wallettopup;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.constant.WalletReferenceType;
import com.project.order_and_delivery_management.core.constant.WalletTopUpStatus;
import com.project.order_and_delivery_management.core.exception.PaymentProviderException;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.entity.WalletTopUp;
import com.project.order_and_delivery_management.payment.internal.mapper.WalletTopUpMapper;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationAction;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationCommand;
import com.project.order_and_delivery_management.payment.internal.model.WalletTopUpAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.WalletTopUpRepository;
import com.project.order_and_delivery_management.payment.internal.service.reconciliation.ReconciliationCommandValidator;
import com.project.order_and_delivery_management.wallet.api.dto.request.WalletPostingCommand;
import com.project.order_and_delivery_management.wallet.api.service.ShipperWalletPostingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Service("walletTopUpReconciliationTransactionalService")
@RequiredArgsConstructor
public class ReconciliationTransactionalService {

    private final WalletTopUpRepository topUpRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final ShipperWalletPostingService walletPostingService;
    private final ReconciliationCommandValidator
            commandValidator;
    private final WalletTopUpMapper walletTopUpMapper;

    @Transactional
    public WalletTopUpAttemptReservation apply(
            WalletTopUpAttemptReservation reservation,
            PaymentReconciliationCommand command
    ) {
        Objects.requireNonNull(
                reservation,
                "Wallet top-up reservation is required"
        );

        commandValidator.validate(command);

        LockedState state = lockAndValidate(reservation);
        PaymentAttempt attempt = state.attempt();

        if (attempt.getStatus()
                == PaymentAttemptStatus.SUCCEEDED) {
            validateExistingSuccess(
                    state.topUp(),
                    attempt,
                    command
            );

            return toReservation(state);
        }

        /*
         * Provider-confirmed success vẫn được nhận nếu local attempt
         * trước đó đã FAILED hoặc EXPIRED.
         */
        if (command.action()
                == PaymentReconciliationAction.SUCCEED) {
            ensureProviderCheckout(
                    attempt,
                    command
            );

            applySuccess(state, command);
            return toReservation(state);
        }

        if (!attempt.isNonTerminal()) {
            if (command.action()
                    == PaymentReconciliationAction.KEEP_OPEN) {
                throw uncertainLocalState(
                        "Provider reports an open Wallet top-up"
                                + " for a terminal local attempt"
                );
            }

            return toReservation(state);
        }

        ensureProviderCheckout(
                attempt,
                command
        );

        Instant completedAt = Instant.now();

        switch (command.action()) {
            case KEEP_OPEN -> {
                // CREATED đã được chuyển thành PENDING.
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
                    "Wallet top-up success was not handled"
            );
        }

        return toReservation(state);
    }

    private void applySuccess(
            LockedState state,
            PaymentReconciliationCommand command
    ) {
        PaymentAttempt attempt = state.attempt();
        WalletTopUp topUp = state.topUp();

        attempt.markSucceeded(
                command.providerTransactionId(),
                command.providerStatus(),
                command.paidAt()
        );

        boolean firstSuccessfulTopUp =
                topUp.markPaid(command.paidAt());

        if (!firstSuccessfulTopUp) {
            throw new IllegalStateException(
                    "Wallet top-up was paid by another attempt"
            );
        }

        /*
         * Lock order:
         * WalletTopUp -> PaymentAttempt -> ShipperWallet.
         */
        walletPostingService.creditAvailable(
                new WalletPostingCommand(
                        topUp.getShipperId(),
                        WalletAccountType.OPERATING,
                        topUp.getAmount(),
                        topUp.getCurrency(),
                        walletTopUpOperationKey(
                                topUp.getId()
                        ),
                        WalletReferenceType.WALLET_TOP_UP,
                        topUp.getId(),
                        command.paidAt()
                )
        );
    }

    private LockedState lockAndValidate(
            WalletTopUpAttemptReservation reservation
    ) {
        WalletTopUp topUp = topUpRepository
                .findByIdForUpdate(reservation.topUpId())
                .orElseThrow(() -> new IllegalStateException(
                        "Reconciliation Wallet top-up does not exist"
                ));

        PaymentAttempt attempt = attemptRepository
                .findAttemptForUpdate(reservation.attemptId())
                .orElseThrow(() -> new IllegalStateException(
                        "Reconciliation Wallet top-up attempt does not exist"
                ));

        validateStoredState(
                reservation,
                topUp,
                attempt
        );

        return new LockedState(topUp, attempt);
    }

    private void validateStoredState(
            WalletTopUpAttemptReservation reservation,
            WalletTopUp topUp,
            PaymentAttempt attempt
    ) {
        boolean topUpMatches =
                Objects.equals(
                        topUp.getId(),
                        reservation.topUpId()
                )
                        && Objects.equals(
                        topUp.getShipperId(),
                        reservation.shipperId()
                )
                        && Objects.equals(
                        topUp.getAmount(),
                        reservation.amount()
                )
                        && Objects.equals(
                        topUp.getCurrency(),
                        reservation.currency()
                )
                        && BaseConstant.VND_CURRENCY.equals(
                        topUp.getCurrency()
                )
                        && (topUp.getStatus()
                        == WalletTopUpStatus.PENDING
                        || topUp.getStatus()
                        == WalletTopUpStatus.PAID);

        boolean attemptMatches =
                Objects.equals(
                        attempt.getId(),
                        reservation.attemptId()
                )
                        && attempt.getPaymentId() == null
                        && Objects.equals(
                        attempt.getWalletTopUpId(),
                        topUp.getId()
                )
                        && attempt.getProvider()
                        == PaymentProvider.PAYOS
                        && reservation.provider()
                        == PaymentProvider.PAYOS
                        && Objects.equals(
                        attempt.getExpiresAt(),
                        reservation.expiresAt()
                );

        if (!topUpMatches || !attemptMatches) {
            throw new IllegalStateException(
                    "Reconciliation Wallet top-up"
                            + " does not match reservation"
            );
        }
    }

    private void ensureProviderCheckout(
            PaymentAttempt attempt,
            PaymentReconciliationCommand command
    ) {
        if (attempt.getStatus()
                == PaymentAttemptStatus.CREATED) {
            attempt.markPending(
                    command.providerPaymentLinkId(),
                    command.checkoutUrl(),
                    attempt.getExpiresAt()
            );
            return;
        }

        boolean matches =
                Objects.equals(
                        attempt.getProviderPaymentLinkId(),
                        command.providerPaymentLinkId()
                )
                        && attempt.getCheckoutUrl() != null
                        && !attempt.getCheckoutUrl().isBlank();

        if (!matches) {
            throw uncertainLocalState(
                    "Wallet top-up provider checkout"
                            + " conflicts with stored attempt"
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

    private void validateExistingSuccess(
            WalletTopUp topUp,
            PaymentAttempt attempt,
            PaymentReconciliationCommand command
    ) {
        boolean matches =
                command.action()
                        == PaymentReconciliationAction.SUCCEED
                        && topUp.getStatus()
                        == WalletTopUpStatus.PAID
                        && Objects.equals(
                        topUp.getPaidAt(),
                        command.paidAt()
                )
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
                            + " with successful Wallet top-up"
            );
        }
    }

    private WalletTopUpAttemptReservation toReservation(
            LockedState state
    ) {
        return walletTopUpMapper.toAttemptReservation(
                state.topUp(),
                state.attempt(),
                true
        );
    }

    private String walletTopUpOperationKey(Long topUpId) {
        return BaseConstant.WALLET_TOP_UP_OPERATION_KEY_PREFIX
                + topUpId;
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
            WalletTopUp topUp,
            PaymentAttempt attempt
    ) {
    }
}