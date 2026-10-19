package com.project.order_and_delivery_management.payment.internal.service.wallettopup.impl;

import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.exception.PaymentProviderException;
import com.project.order_and_delivery_management.payment.api.dto.response.WalletTopUpAttemptResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.WalletTopUpResponse;
import com.project.order_and_delivery_management.payment.api.service.ShipperWalletTopUpService;
import com.project.order_and_delivery_management.payment.internal.client.PayosPaymentClient;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.entity.WalletTopUp;
import com.project.order_and_delivery_management.payment.internal.mapper.PayosPaymentReservationMapper;
import com.project.order_and_delivery_management.payment.internal.mapper.WalletTopUpMapper;
import com.project.order_and_delivery_management.payment.internal.model.PaymentCheckoutResult;
import com.project.order_and_delivery_management.payment.internal.model.WalletTopUpAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.WalletTopUpRepository;
import com.project.order_and_delivery_management.payment.internal.service.wallettopup.CheckoutFinalizationTransactionalService;
import com.project.order_and_delivery_management.payment.internal.service.wallettopup.AttemptReconciliationService;
import com.project.order_and_delivery_management.payment.internal.service.wallettopup.AttemptReservationTransactionalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperTopUpServiceImpl
        implements ShipperWalletTopUpService {

    private final AttemptReservationTransactionalService
            reservationService;

    private final CheckoutFinalizationTransactionalService
            finalizationService;

    private final AttemptReconciliationService
            reconciliationService;

    private final WalletTopUpRepository topUpRepository;
    private final PaymentAttemptRepository attemptRepository;

    private final PayosPaymentClient paymentClient;
    private final PayosPaymentReservationMapper
            payosReservationMapper;
    private final WalletTopUpMapper walletTopUpMapper;

    @Override
    public WalletTopUpAttemptResponse createTopUp(
            Long shipperId,
            Long amount,
            String idempotencyKey
    ) {
        WalletTopUpAttemptReservation reservation =
                reservationService.reserve(
                        shipperId,
                        amount,
                        idempotencyKey
                );

        if (reservation.attemptStatus()
                != PaymentAttemptStatus.CREATED) {
            return replayReservation(reservation);
        }

        /*
         * CREATED replay có thể là create-link trước đó bị timeout
         * hoặc local chưa lưu được response. Phải query provider,
         * không tạo link mới.
         */
        if (reservation.reused()) {
            WalletTopUpAttemptReservation reconciled =
                    reconciliationService.reconcile(
                            reservation
                    );

            return replayReservation(reconciled);
        }

        PaymentCheckoutResult checkout;

        try {
            /*
             * Provider HTTP chạy ngoài database transaction.
             */
            checkout = paymentClient.createPaymentLink(
                    payosReservationMapper.fromWalletTopUp(
                            reservation
                    )
            );
        } catch (PaymentProviderException exception) {
            if (!exception.isOutcomeUncertain()) {
                finalizationService.markCreateRejected(
                        reservation,
                        "CREATE_REJECTED",
                        exception.getMessage()
                );
            }

            throw exception;
        }

        WalletTopUpAttemptReservation finalized =
                finalizationService.finalizeCheckout(
                        reservation,
                        checkout
                );

        log.info(
                "Wallet top-up checkout created"
                        + " topUpId={} shipperId={}"
                        + " attemptId={} status={} reused={}",
                finalized.topUpId(),
                finalized.shipperId(),
                finalized.attemptId(),
                finalized.attemptStatus(),
                finalized.reused()
        );

        return toResponse(finalized);
    }

    @Override
    @Transactional(readOnly = true)
    public WalletTopUpResponse getTopUp(
            Long shipperId,
            Long topUpId
    ) {
        requireValidId(shipperId, "Shipper ID");
        requireValidId(topUpId, "Wallet top-up ID");

        WalletTopUp topUp = topUpRepository
                .findByIdAndShipperId(
                        topUpId,
                        shipperId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.SHIPPER_WALLET_TOP_UP_NOT_FOUND
                ));

        PaymentAttempt latestAttempt = attemptRepository
                .findFirstByWalletTopUpIdOrderByIdDesc(
                        topUp.getId()
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Wallet top-up has no Payment Attempt"
                ));

        validateQueryState(
                topUp,
                latestAttempt
        );

        return walletTopUpMapper.toTopUpResponse(
                topUp,
                latestAttempt
        );
    }

    private WalletTopUpAttemptResponse replayReservation(
            WalletTopUpAttemptReservation reservation
    ) {
        validateReplayableReservation(reservation);

        log.info(
                "Wallet top-up attempt replayed"
                        + " topUpId={} shipperId={}"
                        + " attemptId={} status={}",
                reservation.topUpId(),
                reservation.shipperId(),
                reservation.attemptId(),
                reservation.attemptStatus()
        );

        return toResponse(reservation);
    }

    private WalletTopUpAttemptResponse toResponse(
            WalletTopUpAttemptReservation reservation
    ) {
        validateOutcome(reservation);

        return walletTopUpMapper.toAttemptResponse(
                reservation
        );
    }

    private void validateReplayableReservation(
            WalletTopUpAttemptReservation reservation
    ) {
        if (reservation.attemptStatus()
                == PaymentAttemptStatus.PENDING
                && (reservation.checkoutUrl() == null
                || reservation.checkoutUrl().isBlank())) {
            throw new IllegalStateException(
                    "Pending Wallet top-up attempt"
                            + " has no checkout URL"
            );
        }
    }

    private void validateOutcome(
            WalletTopUpAttemptReservation reservation
    ) {
        boolean successfulState =
                reservation.attemptStatus()
                        == PaymentAttemptStatus.SUCCEEDED
                        ? reservation.topUpStatus()
                        == WalletTopUpStatus.PAID
                        && reservation.paidAt() != null
                        : reservation.topUpStatus()
                        == WalletTopUpStatus.PENDING
                        && reservation.paidAt() == null;

        if (!successfulState) {
            throw new IllegalStateException(
                    "Wallet top-up result is inconsistent"
            );
        }
    }

    private void validateQueryState(
            WalletTopUp topUp,
            PaymentAttempt attempt
    ) {
        boolean matches =
                topUp.getId() != null
                        && topUp.getShipperId() != null
                        && topUp.getAmount() != null
                        && topUp.getAmount() > 0
                        && BaseConstant.VND_CURRENCY.equals(
                        topUp.getCurrency()
                )
                        && topUp.getStatus() != null
                        && attempt.getId() != null
                        && attempt.getPaymentId() == null
                        && Objects.equals(
                        attempt.getWalletTopUpId(),
                        topUp.getId()
                )
                        && attempt.getProvider()
                        == PaymentProvider.PAYOS
                        && attempt.getStatus() != null
                        && attempt.getExpiresAt() != null;

        if (!matches) {
            throw new IllegalStateException(
                    "Stored Wallet top-up query state is invalid"
            );
        }
    }

    private void requireValidId(
            Long id,
            String fieldName
    ) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }

}