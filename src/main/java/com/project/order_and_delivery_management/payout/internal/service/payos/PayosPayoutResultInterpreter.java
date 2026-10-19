package com.project.order_and_delivery_management.payout.internal.service.payos;

import com.project.order_and_delivery_management.payout.internal.model.PayoutResultAction;
import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutResult;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@ConditionalOnExpression(
        "'${payout.enabled:false}' == 'true'"
                + " or ("
                + "'${refund.enabled:false}' == 'true'"
                + " and "
                + "'${refund.provider:MOCK}'"
                + " == 'PAYOS_PAYOUT'"
                + ")"
)
public class PayosPayoutResultInterpreter {

    private static final Set<String>
            OPEN_APPROVAL_STATES = Set.of(
            "DRAFTING",
            "SUBMITTED",
            "APPROVED",
            "SCHEDULED",
            "PROCESSING",
            "PARTIAL_COMPLETED"
    );

    private static final Set<String>
            SUCCESS_APPROVAL_STATES = Set.of(
            "COMPLETED",
            /*
             * API reference hiện có ví dụ SUCCEEDED trong
             * approvalState dù SDK dùng COMPLETED.
             */
            "SUCCEEDED"
    );

    private static final Set<String>
            FAILED_APPROVAL_STATES = Set.of(
            "REJECTED",
            "CANCELLED",
            "FAILED"
    );

    private static final Set<String>
            OPEN_TRANSACTION_STATES = Set.of(
            "RECEIVED",
            "PROCESSING",
            "ON_HOLD"
    );

    private static final Set<String>
            FAILED_TRANSACTION_STATES = Set.of(
            "CANCELLED",
            "FAILED"
    );

    public PayoutResultAction interpret(
            PayosPayoutResult result
    ) {
        if (result == null) {
            throw new IllegalArgumentException(
                    "payOS payout result is required"
            );
        }

        String approvalState = result.approvalState();
        String transactionState = result.transactionState();

        if (SUCCESS_APPROVAL_STATES.contains(approvalState)
                && "SUCCEEDED".equals(transactionState)) {
            return PayoutResultAction.SUCCEED;
        }

        if (FAILED_APPROVAL_STATES.contains(approvalState)
                && FAILED_TRANSACTION_STATES.contains(
                transactionState
        )) {
            return PayoutResultAction.FAIL;
        }

        if (OPEN_APPROVAL_STATES.contains(approvalState)
                && OPEN_TRANSACTION_STATES.contains(
                transactionState
        )) {
            return PayoutResultAction.KEEP_OPEN;
        }

        /*
         * Bao gồm REVERSED và các tổ hợp trạng thái mâu thuẫn.
         * MVP không capture hoặc release trong trường hợp này.
         */
        return PayoutResultAction.KEEP_UNKNOWN;
    }
}