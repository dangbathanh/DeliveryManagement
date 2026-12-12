package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.model.RefreshTokenAccountData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.service.ShipperSessionService;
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
public class ShipperSessionServiceImpl implements ShipperSessionService {

    private final ShipperRepository shipperRepository;
    private final RefreshSessionService refreshSessionService;

    @Override
    @Transactional
    public AuthTokenResponse rotate(String refreshToken) {
        RefreshTokenAccountData tokenAccount =
                refreshSessionService.getAccountFromRefreshToken(
                        AccountType.SHIPPER,
                        refreshToken
                );

        Shipper shipper = loadEligibleShipper(tokenAccount.accountId());

        return refreshSessionService.rotateSession(
                AccountType.SHIPPER,
                refreshToken,
                new AccountTokenData(shipper.getId(), Set.of())
        );
    }

    @Override
    public void revoke(String refreshToken) {
        refreshSessionService.revokeSession(
                AccountType.SHIPPER,
                refreshToken
        );
    }

    private Shipper loadEligibleShipper(Long shipperId) {
        Shipper shipper = shipperRepository.findByIdForUpdate(shipperId)
                .orElseThrow(this::tokenInvalid);

        shipper.restoreExpiredSuspension(Instant.now());
        rejectIneligibleShipper(shipper);

        return shipper;
    }

    private void rejectIneligibleShipper(Shipper shipper) {
        String errorCode = switch (shipper.getAccessStatus()) {
            case ACTIVE -> null;
            case INACTIVE -> ErrorCode.ACCOUNT_INACTIVE;
            case SUSPENDED -> ErrorCode.ACCOUNT_SUSPENDED;
            case BANNED -> ErrorCode.ACCOUNT_BANNED;
        };

        if (errorCode == null) {
            return;
        }

        refreshSessionService.revokeAllSessions(
                AccountType.SHIPPER,
                shipper.getId()
        );

        throw new BusinessException(
                HttpStatus.FORBIDDEN,
                errorCode
        );
    }

    private BusinessException tokenInvalid() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.TOKEN_INVALID
        );
    }
}
