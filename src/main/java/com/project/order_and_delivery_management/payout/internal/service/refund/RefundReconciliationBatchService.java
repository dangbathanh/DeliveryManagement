package com.project.order_and_delivery_management.payout.internal.service.refund;

import com.project.order_and_delivery_management.core.constant.RefundDisbursementStatus;
import com.project.order_and_delivery_management.core.exception.RefundProviderException;
import com.project.order_and_delivery_management.payout.internal.config.RefundReconciliationProperties;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderResult;
import com.project.order_and_delivery_management.payout.internal.model.RefundReconciliationTarget;
import com.project.order_and_delivery_management.payout.internal.repository.RefundDisbursementRepository;
import com.project.order_and_delivery_management.payout.internal.service.refund.provider.RefundProviderRouter;
import com.project.order_and_delivery_management.payout.internal.service.refundaccount.CustomerRefundAccountNameRecorder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "refund",
        name = {
                "enabled",
                "reconciliation.enabled"
        },
        havingValue = "true"
)
public class RefundReconciliationBatchService {

    private static final Set<RefundDisbursementStatus>
            RECONCILIATION_STATUSES = Set.of(
            RefundDisbursementStatus.SUBMISSION_UNKNOWN,
            RefundDisbursementStatus.PROCESSING
    );

    private final RefundDisbursementRepository
            disbursementRepository;
    private final RefundDisbursementSubmissionService
            submissionService;
    private final RefundProviderRouter providerRouter;
    private final RefundDisbursementFinalizationTransactionalService
            finalizationService;
    private final RefundReconciliationProperties properties;
    private final CustomerRefundAccountNameRecorder
            accountNameRecorder;

    public synchronized void reconcileDueRefunds() {
        Instant cutoff = Instant.now().minus(
                properties.getRetryDelay()
        );

        List<Long> candidateIds = disbursementRepository
                .findReconciliationCandidateIds(
                        RECONCILIATION_STATUSES,
                        cutoff,
                        PageRequest.of(
                                0,
                                properties.getBatchSize()
                        )
                );

        for (Long disbursementId : candidateIds) {
            reconcileOneSafely(
                    disbursementId,
                    cutoff
            );
        }
    }

    private void reconcileOneSafely(
            Long disbursementId,
            Instant cutoff
    ) {
        try {
            reconcileOne(disbursementId, cutoff);
        } catch (RuntimeException exception) {
            log.error(
                    "Refund reconciliation failed"
                            + " disbursementId={}",
                    disbursementId,
                    exception
            );
        }
    }

    private void reconcileOne(
            Long disbursementId,
            Instant cutoff
    ) {
        Optional<RefundReconciliationTarget> prepared =
                submissionService.prepareReconciliation(
                        disbursementId,
                        cutoff
                );

        if (prepared.isEmpty()) {
            return;
        }

        RefundReconciliationTarget target =
                prepared.get();

        try {
            RefundProviderResult result =
                    queryOrRetry(target);

            finalizationService.applyProviderResult(
                    disbursementId,
                    result
            );
            recordProviderAccountNameBestEffort(
                    disbursementId,
                    result.accountName()
            );
        } catch (RefundProviderException exception) {
            handleProviderFailure(
                    disbursementId,
                    exception
            );
        }
    }

    private void recordProviderAccountNameBestEffort(
            Long disbursementId,
            String accountName
    ) {
        try {
            accountNameRecorder.recordIfCurrent(
                    disbursementId,
                    accountName
            );
        } catch (RuntimeException exception) {
            log.warn(
                    "Could not record customer refund"
                            + " account name"
                            + " disbursementId={}",
                    disbursementId,
                    exception
            );
        }
    }

    private RefundProviderResult queryOrRetry(
            RefundReconciliationTarget target
    ) {
        if (hasText(target.providerPayoutId())) {
            return providerRouter.get(
                    target.providerPayoutId(),
                    target.submission()
            );
        }

        Optional<RefundProviderResult> existing =
                providerRouter.findByReference(
                        target.submission()
                );

        return existing.orElseGet(() -> providerRouter.submit(
                target.submission()
        ));

        /*
         * Provider chưa quan sát thấy payout.
         * Retry create bằng đúng reference và idempotency key cũ.
         */
    }

    private void handleProviderFailure(
            Long disbursementId,
            RefundProviderException exception
    ) {
        if (exception.isOutcomeUncertain()) {
            finalizationService.recordReconciliationAttempt(
                    disbursementId
            );

            log.warn(
                    "Refund reconciliation outcome is uncertain"
                            + " disbursementId={}",
                    disbursementId
            );
            return;
        }

        /*
         * Lệnh bị từ chối chắc chắn nhưng nghĩa vụ hoàn tiền
         * vẫn còn, do đó chuyển xử lý thủ công.
         */
        finalizationService.markSubmissionRejected(
                disbursementId
        );

        log.warn(
                "Refund reconciliation was rejected"
                        + " disbursementId={}",
                disbursementId
        );
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}