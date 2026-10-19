package com.project.order_and_delivery_management.payout.internal.service.refund;

import com.project.order_and_delivery_management.core.constant.RefundDisbursementStatus;
import com.project.order_and_delivery_management.payout.internal.entity.RefundDisbursement;
import com.project.order_and_delivery_management.payout.internal.mapper.RefundDisbursementMapper;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderSubmission;
import com.project.order_and_delivery_management.payout.internal.model.RefundReconciliationTarget;
import com.project.order_and_delivery_management.payout.internal.repository.RefundDisbursementRepository;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionContext;
import com.project.order_and_delivery_management.payout.internal.service.security.PayoutEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
public class RefundDisbursementSubmissionService {

    private final RefundDisbursementRepository
            disbursementRepository;
    private final PayoutEncryptionService encryptionService;
    private final RefundDisbursementMapper
            disbursementMapper;

    @Transactional(readOnly = true)
    public Optional<RefundProviderSubmission> prepare(
            Long disbursementId
    ) {
        RefundDisbursement disbursement =
                findDisbursement(disbursementId);

        if (disbursement == null
                || disbursement.getStatus()
                != RefundDisbursementStatus.RESERVED) {
            return Optional.empty();
        }

        return Optional.of(
                toSubmission(disbursement)
        );
    }

    @Transactional(readOnly = true)
    public Optional<RefundReconciliationTarget>
    prepareReconciliation(
            Long disbursementId,
            Instant cutoff
    ) {
        if (cutoff == null) {
            throw new IllegalArgumentException(
                    "Reconciliation cutoff is required"
            );
        }

        RefundDisbursement disbursement =
                findDisbursement(disbursementId);

        if (disbursement == null
                || !isReconciliationStatus(
                disbursement.getStatus()
        )) {
            return Optional.empty();
        }

        Instant previousAttempt =
                disbursement.getLastReconciledAt() != null
                        ? disbursement.getLastReconciledAt()
                        : disbursement.getSubmittedAt();

        if (previousAttempt == null) {
            previousAttempt = disbursement.getReservedAt();
        }

        if (previousAttempt == null
                || previousAttempt.isAfter(cutoff)) {
            return Optional.empty();
        }

        return Optional.of(
                new RefundReconciliationTarget(
                        disbursement.getId(),
                        disbursement.getProviderPayoutId(),
                        toSubmission(disbursement)
                )
        );
    }

    private RefundDisbursement findDisbursement(
            Long disbursementId
    ) {
        if (disbursementId == null
                || disbursementId <= 0) {
            throw new IllegalArgumentException(
                    "Disbursement ID must be greater than zero"
            );
        }

        return disbursementRepository
                .findById(disbursementId)
                .orElse(null);
    }

    private boolean isReconciliationStatus(
            RefundDisbursementStatus status
    ) {
        return status
                == RefundDisbursementStatus.PROCESSING
                || status
                == RefundDisbursementStatus.SUBMISSION_UNKNOWN;
    }

    private RefundProviderSubmission toSubmission(
            RefundDisbursement disbursement
    ) {
        String accountNumber = encryptionService.decrypt(
                disbursement
                        .getDestinationAccountNumberCiphertext(),
                disbursement
                        .getDestinationAccountNumberKeyId(),
                PayoutEncryptionContext.forRefundDisbursement(
                        disbursement.getProviderReference()
                )
        );

        return disbursementMapper.toSubmission(
                disbursement,
                accountNumber
        );
    }

}