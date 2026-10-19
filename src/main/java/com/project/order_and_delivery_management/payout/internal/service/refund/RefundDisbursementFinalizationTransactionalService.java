package com.project.order_and_delivery_management.payout.internal.service.refund;

import com.project.order_and_delivery_management.payment.api.service.PaymentRefundFinalizationService;
import com.project.order_and_delivery_management.payout.internal.entity.RefundDisbursement;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderResult;
import com.project.order_and_delivery_management.payout.internal.repository.RefundDisbursementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
public class RefundDisbursementFinalizationTransactionalService {

    private static final String
            SUBMISSION_REJECTED_REASON =
            "PROVIDER_SUBMISSION_REJECTED";

    private final RefundDisbursementRepository
            disbursementRepository;
    private final PaymentRefundFinalizationService
            refundFinalizationService;

    @Transactional
    public void applyProviderResult(
            Long disbursementId,
            RefundProviderResult result
    ) {
        if (result == null || result.action() == null) {
            throw new IllegalArgumentException(
                    "Refund provider result is required"
            );
        }

        RefundDisbursement disbursement =
                lockDisbursement(disbursementId);

        if (disbursement.getStatus().isTerminal()) {
            return;
        }

        requireMatchingReference(
                disbursement,
                result.providerReference()
        );

        Instant observedAt = Instant.now();

        switch (result.action()) {
            case PROCESSING -> {
                disbursement.markProcessing(
                        result.providerPayoutId(),
                        result.providerTransactionId(),
                        result.approvalState(),
                        result.transactionState(),
                        observedAt
                );

                refundFinalizationService.markProcessing(
                        disbursement.getRefundId(),
                        observedAt
                );
            }

            case SUBMISSION_UNKNOWN -> {
                /*
                 * Response tồn tại nhưng trạng thái provider chưa thể
                 * ánh xạ chắc chắn. Ghi lại provider identifiers trước.
                 */
                disbursement.markProcessing(
                        result.providerPayoutId(),
                        result.providerTransactionId(),
                        result.approvalState(),
                        result.transactionState(),
                        observedAt
                );

                disbursement.markSubmissionUnknown(observedAt);

                refundFinalizationService.markProcessing(
                        disbursement.getRefundId(),
                        observedAt
                );
            }

            case SUCCEEDED -> {
                disbursement.markSucceeded(
                        result.providerPayoutId(),
                        result.providerTransactionId(),
                        result.approvalState(),
                        result.transactionState(),
                        observedAt
                );

                refundFinalizationService.markSucceeded(
                        disbursement.getRefundId(),
                        observedAt
                );
            }

            case MANUAL_REVIEW -> {
                /*
                 * Ghi provider identifiers trước khi chuyển terminal.
                 */
                disbursement.markProcessing(
                        result.providerPayoutId(),
                        result.providerTransactionId(),
                        result.approvalState(),
                        result.transactionState(),
                        observedAt
                );

                String reason =
                        hasText(result.manualReviewReason())
                                ? result.manualReviewReason()
                                : SUBMISSION_REJECTED_REASON;

                disbursement.markManualReview(
                        reason,
                        observedAt
                );

                refundFinalizationService.markManualReview(
                        disbursement.getRefundId(),
                        reason,
                        observedAt
                );
            }
        }
    }

    @Transactional
    public void markSubmissionUnknown(
            Long disbursementId
    ) {
        RefundDisbursement disbursement =
                lockDisbursement(disbursementId);

        if (disbursement.getStatus().isTerminal()) {
            return;
        }

        Instant observedAt = Instant.now();

        disbursement.markSubmissionUnknown(observedAt);

        refundFinalizationService.markProcessing(
                disbursement.getRefundId(),
                observedAt
        );
    }

    @Transactional
    public void markSubmissionRejected(
            Long disbursementId
    ) {
        RefundDisbursement disbursement =
                lockDisbursement(disbursementId);

        if (disbursement.getStatus().isTerminal()) {
            return;
        }

        Instant observedAt = Instant.now();

        disbursement.markManualReview(
                SUBMISSION_REJECTED_REASON,
                observedAt
        );

        refundFinalizationService.markManualReview(
                disbursement.getRefundId(),
                SUBMISSION_REJECTED_REASON,
                observedAt
        );
    }

    @Transactional
    public void recordReconciliationAttempt(
            Long disbursementId
    ) {
        RefundDisbursement disbursement =
                lockDisbursement(disbursementId);

        if (disbursement.getStatus().isTerminal()) {
            return;
        }

        disbursement.recordReconciliationAttempt(
                Instant.now()
        );
    }

    private RefundDisbursement lockDisbursement(
            Long disbursementId
    ) {
        if (disbursementId == null
                || disbursementId <= 0) {
            throw new IllegalArgumentException(
                    "Disbursement ID must be greater than zero"
            );
        }

        return disbursementRepository
                .findByIdForUpdate(disbursementId)
                .orElseThrow(() -> new IllegalStateException(
                        "Refund disbursement does not exist"
                ));
    }

    private void requireMatchingReference(
            RefundDisbursement disbursement,
            String providerReference
    ) {
        if (!disbursement.getProviderReference()
                .equals(providerReference)) {
            throw new IllegalStateException(
                    "Refund provider reference does not match"
            );
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}