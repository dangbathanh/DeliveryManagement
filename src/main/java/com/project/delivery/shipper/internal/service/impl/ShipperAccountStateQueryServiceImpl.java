package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.service.ShipperAccountStateQueryService;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ShipperAccountStateQueryServiceImpl
        implements ShipperAccountStateQueryService {

    private final ShipperRepository shipperRepository;

    @Override
    @Transactional
    public boolean isActive(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }

        Shipper shipper = shipperRepository
                .findByIdForUpdate(shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ShipperErrorCode.SHIPPER_NOT_FOUND
                ));

        shipper.restoreExpiredSuspension(Instant.now());

        return shipper.getAccessStatus() == ShipperAccessStatus.ACTIVE
                && shipper.getOnboardingStatus()
                == ShipperOnboardingStatus.APPROVED;
    }
}
