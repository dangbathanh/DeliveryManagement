package com.project.delivery.payout.internal.service.refund.provider;

import com.project.delivery.core.constant.RefundProvider;
import com.project.delivery.core.exception.PayoutProviderException;
import com.project.delivery.core.exception.RefundProviderException;
import com.project.delivery.payout.internal.client.PayosPayoutClient;
import com.project.delivery.payout.internal.mapper.RefundPayosMapper;
import com.project.delivery.payout.internal.model.PayosPayoutResult;
import com.project.delivery.payout.internal.model.PayosPayoutSubmission;
import com.project.delivery.payout.internal.model.RefundProviderResult;
import com.project.delivery.payout.internal.model.RefundProviderSubmission;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${refund.enabled:false}' == 'true'"
                + " and "
                + "'${refund.provider:MOCK}'"
                + " == 'PAYOS_PAYOUT'"
)
public class PayosRefundProviderClient
        implements RefundProviderClient {

    private final PayosPayoutClient payoutClient;
    private final RefundPayosMapper refundPayosMapper;
    private final PayosRefundResultInterpreter
            resultInterpreter;


    @Override
    public boolean supports(RefundProvider provider) {
        return provider == RefundProvider.PAYOS_PAYOUT;
    }

    @Override
    public RefundProviderResult submit(
            RefundProviderSubmission submission
    ) {
        validateSubmission(submission);

        PayosPayoutSubmission payoutSubmission =
                refundPayosMapper.toSubmission(submission);

        try {
            PayosPayoutResult payoutResult =
                    payoutClient.createPayout(
                            payoutSubmission
                    );

            return resultInterpreter.interpret(
                    payoutResult
            );
        } catch (PayoutProviderException exception) {
            throw translateProviderException(exception);
        }
    }

    @Override
    public RefundProviderResult get(
            String providerPayoutId,
            RefundProviderSubmission expectedSubmission
    ) {
        validateSubmission(expectedSubmission);

        PayosPayoutSubmission payoutSubmission =
                refundPayosMapper.toSubmission(
                        expectedSubmission
                );

        try {
            PayosPayoutResult payoutResult =
                    payoutClient.getPayout(
                            providerPayoutId,
                            payoutSubmission
                    );

            return resultInterpreter.interpret(
                    payoutResult
            );
        } catch (PayoutProviderException exception) {
            throw translateProviderException(exception);
        }
    }

    @Override
    public Optional<RefundProviderResult> findByReference(
            RefundProviderSubmission expectedSubmission
    ) {
        validateSubmission(expectedSubmission);

        PayosPayoutSubmission payoutSubmission =
                refundPayosMapper.toSubmission(
                        expectedSubmission
                );

        try {
            return payoutClient
                    .findByReference(payoutSubmission)
                    .map(resultInterpreter::interpret);
        } catch (PayoutProviderException exception) {
            throw translateProviderException(exception);
        }
    }

    private void validateSubmission(
            RefundProviderSubmission submission
    ) {
        boolean valid = submission != null
                && submission.provider()
                == RefundProvider.PAYOS_PAYOUT
                && submission.refundId() != null
                && submission.refundId() > 0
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
                    "payOS refund submission is invalid"
            );
        }
    }

    private RefundProviderException
    translateProviderException(
            PayoutProviderException exception
    ) {
        return new RefundProviderException(
                "payOS refund payout operation failed",
                exception,
                exception.isOutcomeUncertain()
        );
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}