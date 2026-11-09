package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.service.ShipperStatusQueryService;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShipperStatusQueryServiceImpl
        implements ShipperStatusQueryService {

    private final ShipperRepository shipperRepository;

    @Override
    public boolean isActiveAndOnline(Long shipperId) {
        validateShipperId(shipperId);

        return shipperRepository
                .existsByIdAndAccessStatusAndOnboardingStatusAndOnlineStatus(
                        shipperId,
                        ShipperAccessStatus.ACTIVE,
                        ShipperOnboardingStatus.APPROVED,
                        ShipperOnlineStatus.ONLINE
                );
    }

    @Override
    public Set<Long> findActiveAndOnlineShipperIds(
            Set<Long> shipperIds
    ) {
        validateShipperIds(shipperIds);

        if (shipperIds.isEmpty()) {
            return Set.of();
        }

        return Set.copyOf(
                shipperRepository.findIdsByStatuses(
                        shipperIds,
                        ShipperAccessStatus.ACTIVE,
                        ShipperOnboardingStatus.APPROVED,
                        ShipperOnlineStatus.ONLINE
                )
        );
    }

    private void validateShipperId(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }
    }

    private void validateShipperIds(Set<Long> shipperIds) {
        if (shipperIds == null) {
            throw new IllegalArgumentException(
                    "Shipper IDs must not be null"
            );
        }

        if (shipperIds.stream().anyMatch(
                shipperId -> shipperId == null || shipperId <= 0
        )) {
            throw new IllegalArgumentException(
                    "Shipper IDs must be greater than zero"
            );
        }
    }
}
