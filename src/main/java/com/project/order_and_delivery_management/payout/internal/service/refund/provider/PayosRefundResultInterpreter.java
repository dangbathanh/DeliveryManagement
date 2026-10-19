package com.project.order_and_delivery_management.payout.internal.service.refund.provider;

import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutResult;
import com.project.order_and_delivery_management.payout.internal.model.PayoutResultAction;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderResult;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderResultAction;
import com.project.order_and_delivery_management.payout.internal.service.payos.PayosPayoutResultInterpreter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${refund.enabled:false}' == 'true'"
                + " and "
                + "'${refund.provider:MOCK}'"
                + " == 'PAYOS_PAYOUT'"
)
public class PayosRefundResultInterpreter {

    private static final String PAYOUT_REJECTED_REASON =
            "PAYOS_PAYOUT_REJECTED";

    private final PayosPayoutResultInterpreter
            payoutResultInterpreter;

    public RefundProviderResult interpret(
            PayosPayoutResult result
    ) {
        if (result == null) {
            throw new IllegalArgumentException(
                    "payOS payout result is required"
            );
        }

        PayoutResultAction payoutAction =
                payoutResultInterpreter.interpret(result);

        RefundProviderResultAction refundAction =
                toRefundAction(payoutAction);

        return new RefundProviderResult(
                refundAction,
                result.providerPayoutId(),
                result.providerTransactionId(),
                result.providerReference(),
                result.approvalState(),
                result.transactionState(),
                result.accountName(),
                manualReviewReason(payoutAction)
        );
    }

    private RefundProviderResultAction toRefundAction(
            PayoutResultAction action
    ) {
        return switch (action) {
            case KEEP_OPEN ->
                    RefundProviderResultAction.PROCESSING;

            case KEEP_UNKNOWN ->
                    RefundProviderResultAction
                            .SUBMISSION_UNKNOWN;

            case SUCCEED ->
                    RefundProviderResultAction.SUCCEEDED;

            /*
             * Lệnh chi thất bại không xóa nghĩa vụ hoàn tiền.
             */
            case FAIL ->
                    RefundProviderResultAction.MANUAL_REVIEW;
        };
    }

    private String manualReviewReason(
            PayoutResultAction action
    ) {
        return action == PayoutResultAction.FAIL
                ? PAYOUT_REJECTED_REASON
                : null;
    }
}