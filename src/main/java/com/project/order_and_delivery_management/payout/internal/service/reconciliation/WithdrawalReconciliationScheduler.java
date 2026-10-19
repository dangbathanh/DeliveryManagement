package com.project.order_and_delivery_management.payout.internal.service.reconciliation;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = {
                "enabled",
                "reconciliation.enabled"
        },
        havingValue = "true"
)
public class WithdrawalReconciliationScheduler {

    private final WithdrawalReconciliationBatchService batchService;

    @Scheduled(
            fixedDelayString =
                    "${payout.reconciliation.fixed-delay}",
            initialDelayString =
                    "${payout.reconciliation.initial-delay}"
    )
    public void reconcileWithdrawals() {
        batchService.reconcileDueWithdrawals();
    }
}