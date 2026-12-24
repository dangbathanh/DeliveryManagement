package com.project.delivery.customer.internal.service;

import com.project.delivery.core.config.AccountAccessProperties;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerSuspensionExpiryBatchService {

    private final CustomerRepository customerRepository;
    private final CustomerSuspensionExpiryTransactionalService expiryTransactionalService;
    private final AccountAccessProperties accountAccessProperties;

    public void restoreExpired() {
        int batchSize = accountAccessProperties.getSuspensionExpiry().getBatchSize();
        Instant now = Instant.now();
        long lastCustomerId = 0;
        List<Long> customerIds;

        do {
            customerIds = customerRepository.findExpiredSuspensionIds(
                    now,
                    lastCustomerId,
                    PageRequest.ofSize(batchSize)
            );

            for (Long customerId : customerIds) {
                restore(customerId, now);
                lastCustomerId = customerId;
            }
        } while (customerIds.size() == batchSize);
    }

    private void restore(Long customerId, Instant now) {
        try {
            if (expiryTransactionalService.restoreIfExpired(customerId, now)) {
                log.info("Expired Customer suspension restored. customerId={}", customerId);
            }
        } catch (RuntimeException exception) {
            log.error(
                    "Expired Customer suspension could not be restored. customerId={}",
                    customerId,
                    exception
            );
        }
    }
}
