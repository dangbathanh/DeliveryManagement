package com.project.delivery.shipper.internal.service;

import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ShipperLoginAccountStateService {

    private final ShipperRepository shipperRepository;

    @Transactional
    public AccountTokenData loadEligibleAccount(Long shipperId) {
        Shipper shipper = shipperRepository.findById(shipperId)
                .orElseThrow(this::badCredentials);

        shipper.restoreExpiredSuspension(Instant.now());

        ShipperAccessStatus accessStatus = shipper.getAccessStatus();

        if (accessStatus == ShipperAccessStatus.SUSPENDED) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        if (accessStatus == ShipperAccessStatus.BANNED) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_BANNED
            );
        }

        if (accessStatus != ShipperAccessStatus.ACTIVE) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_INACTIVE
            );
        }

        return new AccountTokenData(shipper.getId(), Set.of());
    }

    private BusinessException badCredentials() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.BAD_CREDENTIALS
        );
    }
}
