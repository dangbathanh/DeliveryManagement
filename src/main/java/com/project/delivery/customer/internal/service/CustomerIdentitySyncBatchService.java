package com.project.delivery.customer.internal.service;

import com.project.delivery.core.config.AccountAccessProperties;
import com.project.delivery.core.exception.IdentityProviderException;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerIdentitySyncBatchService {

    private final CustomerRepository customerRepository;
    private final CustomerIdentitySyncService identitySyncService;
    private final AccountAccessProperties accountAccessProperties;

    public void synchronizePending() {
        int batchSize = accountAccessProperties.getIdentitySync().getBatchSize();
        long lastCustomerId = 0;
        List<Long> customerIds;

        do {
            customerIds = customerRepository.findKeycloakSyncPendingIds(
                    lastCustomerId,
                    PageRequest.ofSize(batchSize)
            );

            for (Long customerId : customerIds) {
                if (!synchronize(customerId)) {
                    return;
                }
                lastCustomerId = customerId;
            }
        } while (customerIds.size() == batchSize);
    }

    private boolean synchronize(Long customerId) {
        try {
            identitySyncService.synchronize(customerId);
            return true;
        } catch (IdentityProviderException exception) {
            log.warn(
                    "Customer access sync failed. customerId={}, keycloakUnavailable={}",
                    customerId,
                    exception.isUnavailable(),
                    exception
            );
            return !exception.isUnavailable();
        } catch (RuntimeException exception) {
            log.error(
                    "Customer access sync failed. customerId={}",
                    customerId,
                    exception
            );
            return true;
        }
    }
}
