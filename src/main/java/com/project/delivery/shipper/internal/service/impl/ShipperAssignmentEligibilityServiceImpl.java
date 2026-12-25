package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.dto.response.ShipperAssignmentEligibilitySnapshot;
import com.project.delivery.shipper.api.service.ShipperAssignmentEligibilityService;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShipperAssignmentEligibilityServiceImpl
        implements ShipperAssignmentEligibilityService {

    private final ShipperRepository shipperRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public ShipperAssignmentEligibilitySnapshot lockForAssignment(
            Long shipperId
    ) {
        validateShipperId(shipperId);

        Shipper shipper = shipperRepository
                .findByIdForUpdate(shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ShipperErrorCode.SHIPPER_NOT_FOUND
                ));

        return new ShipperAssignmentEligibilitySnapshot(
                shipper.getId(),
                shipper.getAccessStatus(),
                shipper.getOnboardingStatus(),
                shipper.getOnlineStatus(),
                shipper.getCodAdvanceLimit()
        );
    }

    private void validateShipperId(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }
    }
}
