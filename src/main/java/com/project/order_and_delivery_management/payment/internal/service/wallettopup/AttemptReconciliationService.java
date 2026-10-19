package com.project.order_and_delivery_management.payment.internal.service.wallettopup;

import com.project.order_and_delivery_management.payment.internal.client.PayosPaymentClient;
import com.project.order_and_delivery_management.payment.internal.mapper.PayosPaymentReservationMapper;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationAction;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationCommand;
import com.project.order_and_delivery_management.payment.internal.model.PayosPaymentQueryResult;
import com.project.order_and_delivery_management.payment.internal.model.PayosPaymentReservation;
import com.project.order_and_delivery_management.payment.internal.model.WalletTopUpAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.service.payos.QueryResultInterpreter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;

@Service("walletTopUpAttemptReconciliationService")
@RequiredArgsConstructor
public class AttemptReconciliationService {

    private final PayosPaymentClient paymentClient;
    private final QueryResultInterpreter
            reconciliationService;
    private final ReconciliationTransactionalService
            transactionalService;
    private final PayosPaymentReservationMapper
            payosReservationMapper;

    public WalletTopUpAttemptReservation reconcile(
            WalletTopUpAttemptReservation reservation
    ) {
        Objects.requireNonNull(
                reservation,
                "Wallet top-up reservation is required"
        );

        if (reservation.expiresAt() == null) {
            throw new IllegalStateException(
                    "Wallet top-up attempt expiry is required"
            );
        }

        PayosPaymentReservation payosReservation =
                payosReservationMapper.fromWalletTopUp(
                        reservation
                );

        /*
         * Provider HTTP chạy ngoài database transaction.
         */
        PayosPaymentQueryResult providerResult =
                paymentClient.queryPayment(
                        payosReservation
                );

        PaymentReconciliationCommand command =
                reconciliationService.map(
                        payosReservation,
                        providerResult
                );

        if (shouldCancelExpiredPaymentLink(
                reservation,
                command
        )) {
            providerResult =
                    paymentClient.cancelPaymentLink(
                            payosReservation,
                            "Wallet top-up attempt expired"
                    );

            command = reconciliationService.map(
                    payosReservation,
                    providerResult
            );
        }

        return transactionalService.apply(
                reservation,
                command
        );
    }

    private boolean shouldCancelExpiredPaymentLink(
            WalletTopUpAttemptReservation reservation,
            PaymentReconciliationCommand command
    ) {
        if (command.action()
                != PaymentReconciliationAction.KEEP_OPEN) {
            return false;
        }

        boolean cancellableProviderStatus =
                "PENDING".equals(command.providerStatus())
                        || "PROCESSING".equals(
                        command.providerStatus()
                );

        return cancellableProviderStatus
                && !Instant.now().isBefore(
                reservation.expiresAt()
        );
    }
}