package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.config.AccountAccessProperties;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperSuspensionExpiryBatchService {

    private final ShipperRepository shipperRepository;
    private final ShipperSuspensionExpiryTransactionalService expiryTransactionalService;
    private final AccountAccessProperties accountAccessProperties;

    public void restoreExpired() {
        int batchSize = accountAccessProperties.getSuspensionExpiry().getBatchSize();
        Instant now = Instant.now();
        long lastShipperId = 0;
        List<Long> shipperIds;

        do {
            shipperIds = shipperRepository.findExpiredSuspensionIds(
                    now,
                    lastShipperId,
                    PageRequest.ofSize(batchSize)
            );

            for (Long shipperId : shipperIds) {
                restore(shipperId, now);
                lastShipperId = shipperId;
            }
        } while (shipperIds.size() == batchSize);
    }

    private void restore(Long shipperId, Instant now) {
        try {
            if (expiryTransactionalService.restoreIfExpired(shipperId, now)) {
                log.info("Expired Shipper suspension restored. shipperId={}", shipperId);
            }
        } catch (RuntimeException exception) {
            log.error(
                    "Expired Shipper suspension could not be restored. shipperId={}",
                    shipperId,
                    exception
            );
        }
    }
}
