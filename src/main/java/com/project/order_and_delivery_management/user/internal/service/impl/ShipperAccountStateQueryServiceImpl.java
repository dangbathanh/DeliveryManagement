package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.user.api.service.ShipperAccountStateQueryService;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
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
                        ErrorCode.SHIPPER_NOT_FOUND
                ));

        shipper.restoreExpiredSuspension(Instant.now());

        return shipper.getAccountStatus()
                == AccountStatus.ACTIVE;
    }
}