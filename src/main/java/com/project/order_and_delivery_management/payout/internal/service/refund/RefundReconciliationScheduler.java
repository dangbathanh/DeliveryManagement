package com.project.order_and_delivery_management.payout.internal.service.refund;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "refund",
        name = {
                "enabled",
                "reconciliation.enabled"
        },
        havingValue = "true"
)
public class RefundReconciliationScheduler {

    private final RefundReconciliationBatchService
            batchService;

    @Scheduled(
            fixedDelayString =
                    "${refund.reconciliation.fixed-delay}",
            initialDelayString =
                    "${refund.reconciliation.initial-delay}"
    )
    public void reconcileRefunds() {
        batchService.reconcileDueRefunds();
    }
}