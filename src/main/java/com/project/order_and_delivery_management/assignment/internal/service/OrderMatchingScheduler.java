package com.project.order_and_delivery_management.assignment.internal.service;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "assignment.matching",
        name = "enabled",
        havingValue = "true"
)
public class OrderMatchingScheduler {

    private final OrderMatchingBatchService batchService;

    @Scheduled(
            fixedDelayString =
                    "${assignment.matching.fixed-delay}",
            initialDelayString =
                    "${assignment.matching.initial-delay}"
    )
    public void processDueMatchings() {
        batchService.processDueMatchings();
    }
}