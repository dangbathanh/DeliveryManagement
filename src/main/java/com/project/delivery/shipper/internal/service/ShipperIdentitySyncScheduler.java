package com.project.delivery.shipper.internal.service;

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
public class ShipperIdentitySyncScheduler {

    private final ShipperIdentitySyncBatchService batchService;

    @Scheduled(
            fixedDelayString = "${app.account-access.identity-sync.fixed-delay}",
            initialDelayString = "${app.account-access.identity-sync.initial-delay}"
    )
    public void synchronizePendingShippers() {
        batchService.synchronizePending();
    }
}
