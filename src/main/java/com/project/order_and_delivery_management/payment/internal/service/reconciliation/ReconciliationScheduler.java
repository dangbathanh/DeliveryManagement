package com.project.order_and_delivery_management.payment.internal.service.reconciliation;

import com.project.order_and_delivery_management.payment.internal.service.shippingfee.ExpiryBatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payment.reconciliation",
        name = "enabled",
        havingValue = "true"
)
public class ReconciliationScheduler {

    private final ReconciliationBatchService
            reconciliationBatchService;
    private final ExpiryBatchService
            orderExpiryBatchService;

    @Scheduled(
            fixedDelayString =
                    "${payment.reconciliation.fixed-delay}",
            initialDelayString =
                    "${payment.reconciliation.initial-delay}"
    )
    public void reconcilePaymentsAndExpireOrders() {
        /*
         * Attempt reconciliation phải hoàn tất trước khi Order expiry
         * kiểm tra trạng thái Payment/Attempt hiện hành.
         */
        reconciliationBatchService.reconcileDueAttempts();
        orderExpiryBatchService.expireDueOrders();
    }
}