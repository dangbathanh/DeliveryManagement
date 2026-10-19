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
                "processing.enabled"
        },
        havingValue = "true"
)
public class RefundSubmissionScheduler {

    private final RefundSubmissionBatchService batchService;

    @Scheduled(
            fixedDelayString =
                    "${refund.processing.fixed-delay}",
            initialDelayString =
                    "${refund.processing.initial-delay}"
    )
    public void submitRefunds() {
        batchService.submitReservedRefunds();
    }
}