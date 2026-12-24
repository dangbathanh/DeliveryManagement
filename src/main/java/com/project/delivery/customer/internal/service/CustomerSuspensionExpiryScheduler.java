package com.project.delivery.customer.internal.service;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.account-access.suspension-expiry",
        name = "enabled",
        havingValue = "true"
)
public class CustomerSuspensionExpiryScheduler {

    private final CustomerSuspensionExpiryBatchService batchService;

    @Scheduled(
            fixedDelayString = "${app.account-access.suspension-expiry.fixed-delay}",
            initialDelayString = "${app.account-access.suspension-expiry.initial-delay}"
    )
    public void restoreExpiredCustomers() {
        batchService.restoreExpired();
    }
}
