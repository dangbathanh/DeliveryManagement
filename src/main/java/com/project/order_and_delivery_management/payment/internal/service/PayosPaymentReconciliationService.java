package com.project.order_and_delivery_management.payment.internal.service;

import com.project.order_and_delivery_management.core.exception.PaymentProviderException;
import com.project.order_and_delivery_management.core.util.TextNormalizer;
import com.project.order_and_delivery_management.payment.internal.dto.response.PayosPaymentTransactionData;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationAction;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationCommand;
import com.project.order_and_delivery_management.payment.internal.model.PayosPaymentQueryResult;
import org.springframework.stereotype.Service;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

@Service
public class PayosPaymentReconciliationService {

    private static final DateTimeFormatter
            TRANSACTION_TIME_FORMATTER =
            DateTimeFormatter.ofPattern(
                    "uuuu-MM-dd HH:mm:ss"
            );

    private static final ZoneId PAYOS_ZONE =
            ZoneId.of("Asia/Ho_Chi_Minh");

    public PaymentReconciliationCommand map(
            PaymentAttemptReservation reservation,
            PayosPaymentQueryResult query
    ) {
        Objects.requireNonNull(
                reservation,
                "Payment attempt reservation is required"
        );
        Objects.requireNonNull(
                query,
                "payOS payment query result is required"
        );



        return switch (query.status()) {
            case "PENDING", "PROCESSING", "UNDERPAID" ->
                    keepOpen(query);

            case "PAID" ->
                    succeed(reservation, query);

            case "CANCELLED" -> {
                requireNoCollectedFunds(reservation, query);
                yield terminal(
                        PaymentReconciliationAction.CANCEL,
                        query
                );
            }

            case "EXPIRED" -> {
                requireNoCollectedFunds(reservation, query);
                yield terminal(
                        PaymentReconciliationAction.EXPIRE,
                        query
                );
            }

            case "FAILED" -> {
                requireNoCollectedFunds(reservation, query);
                yield terminal(
                        PaymentReconciliationAction.FAIL,
                        query
                );
            }

            default -> throw uncertainQueryState(
                    "payOS query returned an unknown status"
            );
        };
    }

    private PaymentReconciliationCommand keepOpen(
            PayosPaymentQueryResult query
    ) {
        return new PaymentReconciliationCommand(
                PaymentReconciliationAction.KEEP_OPEN,
                query.providerPaymentLinkId(),
                query.checkoutUrl(),
                query.status(),
                null,
                null,
                null
        );
    }

    private PaymentReconciliationCommand succeed(
            PaymentAttemptReservation reservation,
            PayosPaymentQueryResult query
    ) {
        List<PayosPaymentTransactionData> transactions =
                query.transactions();

        if (!Objects.equals(
                query.amountPaid(),
                reservation.totalAmount()
        )
                || !Objects.equals(
                query.amountRemaining(),
                0L
        )
                || transactions == null
                || transactions.size() != 1) {
            throw uncertainQueryState(
                    "payOS PAID result cannot be represented"
                            + " by one local transaction"
            );
        }

        PayosPaymentTransactionData transaction =
                transactions.getFirst();

        String reference = TextNormalizer.trimToNull(
                transaction.reference()
        );

        if (!Objects.equals(
                transaction.amount(),
                reservation.totalAmount()
        )
                || reference == null
                || reference.length() > 100) {
            throw uncertainQueryState(
                    "payOS PAID transaction is inconsistent"
            );
        }

        Instant paidAt = parseTransactionTime(
                transaction.transactionDateTime()
        );

        return new PaymentReconciliationCommand(
                PaymentReconciliationAction.SUCCEED,
                query.providerPaymentLinkId(),
                query.checkoutUrl(),
                query.status(),
                reference,
                paidAt,
                null
        );
    }

    private PaymentReconciliationCommand terminal(
            PaymentReconciliationAction action,
            PayosPaymentQueryResult query
    ) {
        return new PaymentReconciliationCommand(
                action,
                query.providerPaymentLinkId(),
                query.checkoutUrl(),
                query.status(),
                null,
                null,
                TextNormalizer.trimToNull(
                        query.cancellationReason()
                )
        );
    }

    private void requireNoCollectedFunds(
            PaymentAttemptReservation reservation,
            PayosPaymentQueryResult query
    ) {
        boolean noCollectedFunds =
                Objects.equals(query.amountPaid(), 0L)
                        && Objects.equals(
                        query.amountRemaining(),
                        reservation.totalAmount()
                )
                        && query.transactions() != null
                        && query.transactions().isEmpty();

        if (!noCollectedFunds) {
            throw uncertainQueryState(
                    "payOS terminal result contains payment activity"
            );
        }
    }


    private Instant parseTransactionTime(String value) {
        String normalized =
                TextNormalizer.trimToNull(value);

        if (normalized == null) {
            throw uncertainQueryState(
                    "payOS PAID transaction time is missing"
            );
        }

        try {
            return LocalDateTime.parse(
                            normalized,
                            TRANSACTION_TIME_FORMATTER
                    )
                    .atZone(PAYOS_ZONE)
                    .toInstant();
        } catch (DateTimeException exception) {
            throw uncertainQueryState(
                    "payOS PAID transaction time is invalid"
            );
        }
    }

    private PaymentProviderException uncertainQueryState(
            String message
    ) {
        return new PaymentProviderException(
                message,
                true
        );
    }
}