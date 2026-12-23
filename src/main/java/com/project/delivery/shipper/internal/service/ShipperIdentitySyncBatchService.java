package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.config.AccountAccessProperties;
import com.project.delivery.core.exception.IdentityProviderException;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperIdentitySyncBatchService {

    private final ShipperRepository shipperRepository;
    private final ShipperIdentitySyncService identitySyncService;
    private final AccountAccessProperties accountAccessProperties;

    public void synchronizePending() {
        int batchSize = accountAccessProperties.getIdentitySync().getBatchSize();
        long lastShipperId = 0;
        List<Long> shipperIds;

        do {
            shipperIds = shipperRepository.findKeycloakSyncPendingIds(
                    lastShipperId,
                    PageRequest.ofSize(batchSize)
            );

            for (Long shipperId : shipperIds) {
                if (!synchronize(shipperId)) {
                    return;
                }
                lastShipperId = shipperId;
            }
        } while (shipperIds.size() == batchSize);
    }

    private boolean synchronize(Long shipperId) {
        try {
            identitySyncService.synchronize(shipperId);
            return true;
        } catch (IdentityProviderException exception) {
            log.warn(
                    "Shipper access sync failed. shipperId={}, keycloakUnavailable={}",
                    shipperId,
                    exception.isUnavailable(),
                    exception
            );
            return !exception.isUnavailable();
        } catch (RuntimeException exception) {
            log.error(
                    "Shipper access sync failed. shipperId={}",
                    shipperId,
                    exception
            );
            return true;
        }
    }
}
