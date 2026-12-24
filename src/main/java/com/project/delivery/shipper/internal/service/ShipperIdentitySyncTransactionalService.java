package com.project.delivery.shipper.internal.service;

import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.model.ShipperIdentitySyncState;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ShipperIdentitySyncTransactionalService {

    private final ShipperRepository shipperRepository;

    @Transactional(readOnly = true)
    public Optional<ShipperIdentitySyncState> findPending(Long shipperId) {
        return shipperRepository.findById(shipperId)
                .filter(Shipper::isKeycloakSyncPending)
                .map(shipper -> new ShipperIdentitySyncState(
                        shipper.getId(),
                        shipper.getKeycloakUserId(),
                        shipper.isLoginAllowed()
                ));
    }

    @Transactional
    public void complete(ShipperIdentitySyncState applied) {
        shipperRepository.findByIdForUpdate(applied.shipperId())
                .ifPresent(shipper -> shipper.completeKeycloakSync(
                        applied.loginAllowed()
                ));
    }
}
