package com.project.order_and_delivery_management.payout.internal.service.refund;

import com.project.order_and_delivery_management.core.constant.RefundDisbursementStatus;
import com.project.order_and_delivery_management.core.exception.RefundProviderException;
import com.project.order_and_delivery_management.payout.internal.config.RefundProcessingProperties;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderResult;
import com.project.order_and_delivery_management.payout.internal.model.RefundProviderSubmission;
import com.project.order_and_delivery_management.payout.internal.repository.RefundDisbursementRepository;
import com.project.order_and_delivery_management.payout.internal.service.refund.provider.RefundProviderRouter;
import com.project.order_and_delivery_management.payout.internal.service.refundaccount.CustomerRefundAccountNameRecorder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "refund",
        name = {
                "enabled",
                "processing.enabled"
        },
        havingValue = "true"
)
public class RefundSubmissionBatchService {

    private final RefundDisbursementRepository
            disbursementRepository;
    private final RefundDisbursementSubmissionService
            submissionService;
    private final RefundProviderRouter providerRouter;
    private final RefundDisbursementFinalizationTransactionalService
            finalizationService;
    private final RefundProcessingProperties properties;
    private final CustomerRefundAccountNameRecorder
            accountNameRecorder;

    public synchronized void submitReservedRefunds() {
        List<Long> candidateIds = disbursementRepository
                .findSubmissionCandidateIds(
                        RefundDisbursementStatus.RESERVED,
                        PageRequest.of(
                                0,
                                properties.getBatchSize()
                        )
                );

        for (Long disbursementId : candidateIds) {
            submitOneSafely(disbursementId);
        }
    }

    private void submitOneSafely(Long disbursementId) {
        try {
            submitOne(disbursementId);
        } catch (RuntimeException exception) {
            /*
             * Lỗi một candidate không chặn phần còn lại.
             * Không log account number hoặc provider payload.
             */
            log.error(
                    "Refund submission processing failed"
                            + " disbursementId={}",
                    disbursementId,
                    exception
            );
        }
    }

    private void submitOne(Long disbursementId) {
        Optional<RefundProviderSubmission> prepared =
                submissionService.prepare(disbursementId);

        if (prepared.isEmpty()) {
            return;
        }

        RefundProviderSubmission submission =
                prepared.get();

        try {
            /*
             * Provider HTTP hoặc mock execution chạy ngoài
             * database transaction.
             */
            RefundProviderResult result =
                    providerRouter.submit(submission);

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
            /*
             * Lỗi ghi tên không rollback hoặc làm sai trạng thái
             * Refund đã được finalization thành công.
             */
            log.warn(
                    "Could not record customer refund"
                            + " account name"
                            + " disbursementId={}",
                    disbursementId,
                    exception
            );
        }
    }

    private void handleProviderFailure(
            Long disbursementId,
            RefundProviderException exception
    ) {
        if (exception.isOutcomeUncertain()) {
            finalizationService.markSubmissionUnknown(
                    disbursementId
            );

            log.warn(
                    "Refund submission outcome is uncertain"
                            + " disbursementId={}",
                    disbursementId
            );
            return;
        }

        finalizationService.markSubmissionRejected(
                disbursementId
        );

        log.warn(
                "Refund submission was rejected"
                        + " disbursementId={}",
                disbursementId
        );
    }
}