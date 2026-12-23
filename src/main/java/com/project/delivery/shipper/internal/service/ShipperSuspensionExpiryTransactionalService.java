package com.project.delivery.shipper.internal.service;

import com.project.delivery.shipper.internal.event.ShipperAccessChangedEvent;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ShipperSuspensionExpiryTransactionalService {

    private final ShipperRepository shipperRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public boolean restoreIfExpired(Long shipperId, Instant now) {
        boolean restored = shipperRepository.findByIdForUpdate(shipperId)
                .map(shipper -> shipper.restoreExpiredSuspension(now))
                .orElse(false);

        if (restored) {
            eventPublisher.publishEvent(new ShipperAccessChangedEvent(shipperId));
        }

        return restored;
    }
}
