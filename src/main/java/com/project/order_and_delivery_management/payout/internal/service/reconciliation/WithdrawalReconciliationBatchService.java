package com.project.order_and_delivery_management.payout.internal.service.reconciliation;

import com.project.order_and_delivery_management.core.constant.WithdrawalStatus;
import com.project.order_and_delivery_management.core.exception.PayoutProviderException;
import com.project.order_and_delivery_management.payout.internal.client.PayosPayoutClient;
import com.project.order_and_delivery_management.payout.internal.config.PayoutReconciliationProperties;
import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutResult;
import com.project.order_and_delivery_management.payout.internal.model.WithdrawalReconciliationTarget;
import com.project.order_and_delivery_management.payout.internal.repository.WithdrawalRepository;
import com.project.order_and_delivery_management.payout.internal.service.payoutaccount.PayoutAccountNameRecorder;
import com.project.order_and_delivery_management.payout.internal.service.withdrawal.WithdrawalFinalizationTransactionalService;
import com.project.order_and_delivery_management.payout.internal.service.withdrawal.WithdrawalSubmissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
public class WithdrawalReconciliationBatchService {

    private static final List<WithdrawalStatus>
            RECONCILABLE_STATUSES = List.of(
            WithdrawalStatus.RESERVED,
            WithdrawalStatus.SUBMISSION_UNKNOWN,
            WithdrawalStatus.PROCESSING
    );

    private final WithdrawalRepository withdrawalRepository;
    private final PayoutReconciliationProperties properties;
    private final WithdrawalSubmissionService submissionService;
    private final PayosPayoutClient payoutClient;
    private final WithdrawalFinalizationTransactionalService
            finalizationService;
    private final PayoutAccountNameRecorder
            payoutAccountNameRecorder;

    /*
     * synchronized chỉ ngăn hai lượt scheduler chạy chồng
     * trong cùng một JVM.
     */
    public synchronized void reconcileDueWithdrawals() {
        Instant cutoff = Instant.now()
                .minus(properties.getRetryDelay());

        List<Long> withdrawalIds =
                withdrawalRepository
                        .findDueReconciliationIds(
                                RECONCILABLE_STATUSES,
                                cutoff,
                                PageRequest.of(
                                        0,
                                        properties.getBatchSize()
                                )
                        );

        for (Long withdrawalId : withdrawalIds) {
            reconcileOne(withdrawalId, cutoff);
        }
    }

    private void reconcileOne(
            Long withdrawalId,
            Instant cutoff
    ) {
        try {
            Optional<WithdrawalReconciliationTarget>
                    optionalTarget =
                    submissionService.prepareReconciliation(
                            withdrawalId,
                            cutoff
                    );

            if (optionalTarget.isEmpty()) {
                return;
            }

            WithdrawalReconciliationTarget target =
                    optionalTarget.get();

            /*
             * HTTP provider chạy sau khi transaction đọc đã đóng.
             */
            PayosPayoutResult providerResult =
                    queryOrSubmit(target);

            /*
             * Withdrawal và Wallet được cập nhật nguyên tử trong
             * transaction của finalizationService.
             */
            finalizationService.applyProviderResult(
                    withdrawalId,
                    providerResult
            );

            recordProviderAccountNameBestEffort(
                    withdrawalId,
                    providerResult.accountName()
            );
        } catch (PayoutProviderException exception) {
            /*
             * Lỗi tra cứu hoặc retry không chứng minh payout thất bại.
             * Giữ nguyên tiền đang hold và chỉ dời lần kiểm tra sau.
             */
            finalizationService.markSubmissionUnknown(
                    withdrawalId
            );

            log.warn(
                    "Payout reconciliation provider request failed"
                            + " withdrawalId={}"
                            + " outcomeUncertain={}",
                    withdrawalId,
                    exception.isOutcomeUncertain()
            );
        } catch (RuntimeException exception) {
            log.error(
                    "Payout reconciliation failed"
                            + " withdrawalId={}",
                    withdrawalId,
                    exception
            );
        }
    }

    private PayosPayoutResult queryOrSubmit(
            WithdrawalReconciliationTarget target
    ) {
        if (hasText(target.providerPayoutId())) {
            return payoutClient.getPayout(
                    target.providerPayoutId(),
                    target.submission()
            );
        }

        Optional<PayosPayoutResult> existing =
                payoutClient.findByReference(
                        target.submission()
                );

        return existing.orElseGet(() -> payoutClient.createPayout(
                target.submission()
        ));

        /*
         * Chỉ retry sau khi đã tìm theo referenceId.
         * createPayout tiếp tục dùng cùng providerReference làm
         * x-idempotency-key, nên đây là idempotent retry.
         */
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private void recordProviderAccountNameBestEffort(
            Long withdrawalId,
            String accountName
    ) {
        try {
            payoutAccountNameRecorder.recordIfCurrent(
                    withdrawalId,
                    accountName
            );
        } catch (RuntimeException exception) {
            log.warn(
                    "Could not record provider payout account name"
                            + " withdrawalId={}",
                    withdrawalId,
                    exception
            );
        }
    }


}