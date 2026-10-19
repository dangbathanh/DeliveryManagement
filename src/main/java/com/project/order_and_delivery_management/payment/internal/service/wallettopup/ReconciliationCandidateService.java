package com.project.order_and_delivery_management.payment.internal.service.wallettopup;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.core.constant.WalletTopUpStatus;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.entity.WalletTopUp;
import com.project.order_and_delivery_management.payment.internal.mapper.WalletTopUpMapper;
import com.project.order_and_delivery_management.payment.internal.model.WalletTopUpAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRoutingProjection;
import com.project.order_and_delivery_management.payment.internal.repository.WalletTopUpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

@Service("walletTopUpReconciliationCandidateService")
@RequiredArgsConstructor
public class ReconciliationCandidateService {

    private final WalletTopUpRepository topUpRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final WalletTopUpMapper walletTopUpMapper;

    @Transactional
    public Optional<WalletTopUpAttemptReservation> prepare(
            Long attemptId,
            Instant cutoff
    ) {
        validateInput(attemptId, cutoff);

        PaymentAttemptRoutingProjection routing =
                attemptRepository
                        .findRoutingByAttemptId(attemptId)
                        .orElse(null);

        if (routing == null) {
            return Optional.empty();
        }

        if (!isWalletTopUpRouting(routing)) {
            throw new IllegalStateException(
                    "Reconciliation candidate is not a Wallet top-up"
            );
        }

        /*
         * Lock order:
         * WalletTopUp -> PaymentAttempt.
         */
        WalletTopUp topUp = topUpRepository
                .findByIdForUpdate(
                        routing.getWalletTopUpId()
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Reconciliation candidate Wallet top-up"
                                + " does not exist"
                ));

        PaymentAttempt attempt = attemptRepository
                .findAttemptForUpdate(
                        routing.getAttemptId()
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Reconciliation candidate Wallet top-up"
                                + " attempt does not exist"
                ));

        validateRouting(
                routing,
                topUp,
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

        validateFinancialSnapshot(
                topUp,
                attempt
        );

        return Optional.of(
                walletTopUpMapper.toAttemptReservation(
                        topUp,
                        attempt,
                        true
                )
        );
    }

    private boolean isWalletTopUpRouting(
            PaymentAttemptRoutingProjection routing
    ) {
        return routing.getOrderId() == null
                && routing.getPaymentId() == null
                && routing.getWalletTopUpId() != null;
    }

    private void validateRouting(
            PaymentAttemptRoutingProjection routing,
            WalletTopUp topUp,
            PaymentAttempt attempt
    ) {
        boolean matches =
                Objects.equals(
                        routing.getWalletTopUpId(),
                        topUp.getId()
                )
                        && Objects.equals(
                        routing.getAttemptId(),
                        attempt.getId()
                )
                        && attempt.getPaymentId() == null
                        && Objects.equals(
                        attempt.getWalletTopUpId(),
                        topUp.getId()
                );

        if (!matches) {
            throw new IllegalStateException(
                    "Wallet top-up reconciliation routing"
                            + " is inconsistent"
            );
        }
    }

    private void validateFinancialSnapshot(
            WalletTopUp topUp,
            PaymentAttempt attempt
    ) {
        boolean matches =
                topUp.getShipperId() != null
                        && topUp.getShipperId() > 0
                        && topUp.getAmount() != null
                        && topUp.getAmount() > 0
                        && BaseConstant.VND_CURRENCY.equals(
                        topUp.getCurrency()
                )
                        && topUp.getStatus()
                        == WalletTopUpStatus.PENDING
                        && attempt.getProvider()
                        == PaymentProvider.PAYOS
                        && attempt.getExpiresAt() != null;

        if (!matches) {
            throw new IllegalStateException(
                    "Wallet top-up reconciliation snapshot"
                            + " is inconsistent"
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
}