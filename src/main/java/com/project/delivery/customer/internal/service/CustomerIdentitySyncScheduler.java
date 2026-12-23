package com.project.delivery.customer.internal.service;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.account-access.identity-sync",
        name = "enabled",
        havingValue = "true"
)
public class CustomerIdentitySyncScheduler {

    private final CustomerIdentitySyncBatchService batchService;

    @Scheduled(
            fixedDelayString = "${app.account-access.identity-sync.fixed-delay}",
            initialDelayString = "${app.account-access.identity-sync.initial-delay}"
    )
    public void synchronizePendingCustomers() {
        batchService.synchronizePending();
    }
}
