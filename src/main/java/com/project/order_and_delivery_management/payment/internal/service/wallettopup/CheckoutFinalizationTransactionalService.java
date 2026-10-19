package com.project.order_and_delivery_management.payment.internal.service.wallettopup;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.entity.WalletTopUp;
import com.project.order_and_delivery_management.payment.internal.mapper.WalletTopUpMapper;
import com.project.order_and_delivery_management.payment.internal.model.PaymentCheckoutResult;
import com.project.order_and_delivery_management.payment.internal.model.WalletTopUpAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.WalletTopUpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Service("walletTopUpCheckoutFinalizationTransactionalService")
@RequiredArgsConstructor
public class CheckoutFinalizationTransactionalService {

    private final WalletTopUpRepository topUpRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final WalletTopUpMapper walletTopUpMapper;

    @Transactional
    public WalletTopUpAttemptReservation finalizeCheckout(
            WalletTopUpAttemptReservation reservation,
            PaymentCheckoutResult checkout
    ) {
        Objects.requireNonNull(
                reservation,
                "Wallet top-up reservation is required"
        );
        Objects.requireNonNull(
                checkout,
                "Payment checkout result is required"
        );

        LockedState state = lockAndValidate(reservation);

        if (state.attempt().getStatus()
                != PaymentAttemptStatus.CREATED) {
            return walletTopUpMapper.toAttemptReservation(
                    state.topUp(),
                    state.attempt(),
                    true
            );
        }

        validateCheckout(reservation, checkout);

        state.attempt().markPending(
                checkout.providerPaymentLinkId(),
                checkout.checkoutUrl(),
                checkout.expiresAt()
        );

        return walletTopUpMapper.toAttemptReservation(
                state.topUp(),
                state.attempt(),
                false
        );
    }

    @Transactional
    public void markCreateRejected(
            WalletTopUpAttemptReservation reservation,
            String resultCode,
            String providerMessage
    ) {
        Objects.requireNonNull(
                reservation,
                "Wallet top-up reservation is required"
        );

        LockedState state = lockAndValidate(reservation);

        if (state.attempt().getStatus()
                == PaymentAttemptStatus.CREATED) {
            state.attempt().markFailed(
                    resultCode,
                    providerMessage,
                    Instant.now()
            );
        }
    }

    private LockedState lockAndValidate(
            WalletTopUpAttemptReservation reservation
    ) {
        WalletTopUp topUp = topUpRepository
                .findByIdForUpdate(reservation.topUpId())
                .orElseThrow(() -> new IllegalStateException(
                        "Reserved Wallet top-up does not exist"
                ));

        PaymentAttempt attempt = attemptRepository
                .findAttemptForUpdate(reservation.attemptId())
                .orElseThrow(() -> new IllegalStateException(
                        "Reserved Wallet top-up attempt does not exist"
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
                );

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
                        == PaymentProvider.PAYOS;

        if (!topUpMatches || !attemptMatches) {
            throw new IllegalStateException(
                    "Wallet top-up does not match reservation"
            );
        }
    }

    private void validateCheckout(
            WalletTopUpAttemptReservation reservation,
            PaymentCheckoutResult checkout
    ) {
        if (checkout.providerPaymentLinkId() == null
                || checkout.providerPaymentLinkId().isBlank()) {
            throw new IllegalStateException(
                    "payOS payment link ID is required"
            );
        }

        if (checkout.checkoutUrl() == null
                || checkout.checkoutUrl().isBlank()) {
            throw new IllegalStateException(
                    "payOS checkout URL is required"
            );
        }

        Instant checkoutExpiresAt = checkout.expiresAt();

        if (checkoutExpiresAt == null
                || !checkoutExpiresAt.isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "payOS checkout expiry is invalid"
            );
        }

        if (reservation.expiresAt() == null
                || checkoutExpiresAt.isAfter(
                reservation.expiresAt()
        )) {
            throw new IllegalStateException(
                    "payOS checkout exceeds top-up expiry"
            );
        }
    }

    private record LockedState(
            WalletTopUp topUp,
            PaymentAttempt attempt
    ) {
    }
}