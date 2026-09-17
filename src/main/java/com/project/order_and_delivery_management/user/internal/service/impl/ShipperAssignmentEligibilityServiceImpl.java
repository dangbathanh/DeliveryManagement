package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperAssignmentEligibilitySnapshot;
import com.project.order_and_delivery_management.user.api.service.ShipperAssignmentEligibilityService;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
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
                        ErrorCode.SHIPPER_NOT_FOUND
                ));

        return new ShipperAssignmentEligibilitySnapshot(
                shipper.getId(),
                shipper.getAccountStatus(),
                shipper.getOnlineStatus()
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