package com.project.order_and_delivery_management.payment.internal.service.reconciliation;

import com.project.order_and_delivery_management.core.util.TextNormalizer;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationAction;
import com.project.order_and_delivery_management.payment.internal.model.PaymentReconciliationCommand;
import org.springframework.stereotype.Component;

@Component
public class ReconciliationCommandValidator {

    public void validate(
            PaymentReconciliationCommand command
    ) {
        if (command == null) {
            throw new IllegalArgumentException(
                    "Payment reconciliation command is required"
            );
        }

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

            case SUCCEED -> "PAID".equals(providerStatus);
            case FAIL -> "FAILED".equals(providerStatus);
            case EXPIRE -> "EXPIRED".equals(providerStatus);
            case CANCEL -> "CANCELLED".equals(providerStatus);
        };
    }
}