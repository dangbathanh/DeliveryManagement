package com.project.order_and_delivery_management.payment.internal.service;

import com.project.order_and_delivery_management.payment.internal.client.PayosPaymentClient;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationAction;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationCommand;
import com.project.order_and_delivery_management.payment.internal.model.PayosPaymentQueryResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PaymentAttemptReconciliationService {

    private final PayosPaymentClient paymentClient;
    private final PayosPaymentReconciliationService
            reconciliationService;
    private final PaymentReconciliationTransactionalService
            transactionalService;

    public PaymentAttemptReservation reconcile(
            PaymentAttemptReservation reservation
    ) {
        Objects.requireNonNull(
                reservation,
                "Payment attempt reservation is required"
        );

        if (reservation.expiresAt() == null) {
            throw new IllegalStateException(
                    "Payment attempt expiry is required"
            );
        }

        /*
         * Query provider chạy ngoài database transaction.
         */
        PayosPaymentQueryResult providerResult =
                paymentClient.queryPayment(reservation);

        PaymentReconciliationCommand command =
                reconciliationService.map(
                        reservation,
                        providerResult
                );

        /*
         * Attempt đã hết hạn nhưng provider vẫn mở:
         * đóng link ngoài transaction rồi dùng signed cancel response
         * làm kết quả reconciliation cuối.
         *
         * UNDERPAID không tự động cancel vì đã có payment activity
         * mà local Payment model chưa biểu diễn thanh toán một phần.
         */
        if (shouldCancelExpiredPaymentLink(
                reservation,
                command
        )) {
            providerResult =
                    paymentClient.cancelPaymentLink(
                            reservation,
                            "Payment attempt expired"
                    );

            command = reconciliationService.map(
                    reservation,
                    providerResult
            );
        }

        /*
         * Transaction chỉ bắt đầu sau khi toàn bộ provider HTTP call,
         * signature verification và mapping đã hoàn tất.
         */
        return transactionalService.apply(
                reservation,
                command
        );
    }

    private boolean shouldCancelExpiredPaymentLink(
            PaymentAttemptReservation reservation,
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