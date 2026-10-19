package com.project.order_and_delivery_management.payout.internal.service.refund.provider;

import com.project.order_and_delivery_management.core.constant.RefundProvider;
import com.project.order_and_delivery_management.core.exception.RefundProviderException;
import com.project.order_and_delivery_management.payout.internal.config.MockRefundProperties;
import com.project.order_and_delivery_management.payout.internal.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${refund.enabled:false}' == 'true'"
                + " and '${refund.provider:MOCK}' == 'MOCK'"
)
public class MockRefundProviderClient
        implements RefundProviderClient {

    private final MockRefundProperties properties;

    @Override
    public boolean supports(RefundProvider provider) {
        return provider == RefundProvider.MOCK;
    }

    @Override
    public RefundProviderResult submit(
            RefundProviderSubmission submission
    ) {
        validateSubmission(submission);

        MockRefundOutcome outcome =
                properties.getOutcome();

        return switch (outcome) {
            case SUCCEEDED -> succeeded(submission);
            case PROCESSING -> processing(submission);
            case REJECTED -> rejected(submission);
            case TIMEOUT -> throw new RefundProviderException(
                    "Mock refund provider timed out",
                    true
            );
        };
    }

    @Override
    public RefundProviderResult get(
            String providerPayoutId,
            RefundProviderSubmission expectedSubmission
    ) {
        validateSubmission(expectedSubmission);

        if (!payoutId(expectedSubmission)
                .equals(providerPayoutId)) {
            throw new RefundProviderException(
                    "Mock payout ID does not match",
                    true
            );
        }

        return lookupResult(expectedSubmission);
    }

    @Override
    public Optional<RefundProviderResult> findByReference(
            RefundProviderSubmission expectedSubmission
    ) {
        validateSubmission(expectedSubmission);

        if (properties.getLookupOutcome()
                == MockRefundLookupOutcome.NOT_FOUND) {
            return Optional.empty();
        }

        return Optional.of(
                lookupResult(expectedSubmission)
        );
    }

    private RefundProviderResult succeeded(
            RefundProviderSubmission submission
    ) {
        return new RefundProviderResult(
                RefundProviderResultAction.SUCCEEDED,
                payoutId(submission),
                transactionId(submission),
                submission.providerReference(),
                "SUCCEEDED",
                "SUCCEEDED",
                "MOCK ACCOUNT",
                null
        );
    }

    private RefundProviderResult processing(
            RefundProviderSubmission submission
    ) {
        return new RefundProviderResult(
                RefundProviderResultAction.PROCESSING,
                payoutId(submission),
                transactionId(submission),
                submission.providerReference(),
                "PROCESSING",
                "PROCESSING",
                "MOCK ACCOUNT",
                null
        );
    }

    private RefundProviderResult rejected(
            RefundProviderSubmission submission
    ) {
        return new RefundProviderResult(
                RefundProviderResultAction.MANUAL_REVIEW,
                payoutId(submission),
                transactionId(submission),
                submission.providerReference(),
                "REJECTED",
                "REJECTED",
                null,
                "MOCK_PROVIDER_REJECTED"
        );
    }

    private String payoutId(
            RefundProviderSubmission submission
    ) {
        return "mock-payout-"
                + submission.disbursementId();
    }

    private String transactionId(
            RefundProviderSubmission submission
    ) {
        return "mock-transaction-"
                + submission.disbursementId();
    }

    private void validateSubmission(
            RefundProviderSubmission submission
    ) {
        boolean valid = submission != null
                && submission.disbursementId() != null
                && submission.disbursementId() > 0
                && submission.refundId() != null
                && submission.refundId() > 0
                && submission.provider()
                == RefundProvider.MOCK
                && hasText(submission.providerReference())
                && hasText(
                submission.providerIdempotencyKey()
        )
                && submission.amount() != null
                && submission.amount() > 0
                && "VND".equals(submission.currency())
                && hasText(submission.bankBin())
                && hasText(submission.accountNumber());

        if (!valid) {
            throw new IllegalArgumentException(
                    "Mock refund submission is invalid"
            );
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private RefundProviderResult lookupResult(
            RefundProviderSubmission submission
    ) {
        return switch (properties.getLookupOutcome()) {
            case PROCESSING -> processing(submission);
            case SUCCEEDED -> succeeded(submission);
            case REJECTED -> rejected(submission);

            case TIMEOUT -> throw new RefundProviderException(
                    "Mock refund lookup timed out",
                    true
            );

            case NOT_FOUND -> throw new IllegalStateException(
                    "NOT_FOUND must be handled before mapping"
            );
        };
    }

}