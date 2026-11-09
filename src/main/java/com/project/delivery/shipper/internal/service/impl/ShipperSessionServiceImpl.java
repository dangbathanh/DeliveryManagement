package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.model.RefreshTokenAccountData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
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

        Shipper shipper = loadShipperForSession(
                tokenAccount.accountId()
        );

        return refreshSessionService.rotateSession(
                AccountType.SHIPPER,
                refreshToken,
                toTokenData(shipper)
        );
    }

    @Override
    public void revoke(String refreshToken) {
        refreshSessionService.revokeSession(
                AccountType.SHIPPER,
                refreshToken
        );
    }

    private Shipper loadShipperForSession(Long shipperId) {
        Shipper shipper = shipperRepository.findByIdForUpdate(shipperId)
                .orElseThrow(() -> {
                    revokeAllSessions(shipperId);
                    return tokenInvalid();
                });

        shipper.restoreExpiredSuspension(Instant.now());

        ShipperAccessStatus accessStatus = shipper.getAccessStatus();

        rejectRestrictedShipper(
                shipper.getId(),
                accessStatus
        );

        if (accessStatus == ShipperAccessStatus.INACTIVE) {
            revokeAllSessions(shipper.getId());

            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_INACTIVE
            );
        }

        return shipper;
    }

    private AccountTokenData toTokenData(Shipper shipper) {
        return new AccountTokenData(
                shipper.getId(),
                Set.of()
        );
    }

    private void rejectRestrictedShipper(
            Long shipperId,
            ShipperAccessStatus accessStatus
    ) {
        if (accessStatus == ShipperAccessStatus.SUSPENDED) {
            revokeAllSessions(shipperId);

            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        if (accessStatus == ShipperAccessStatus.BANNED) {
            revokeAllSessions(shipperId);

            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_BANNED
            );
        }
    }

    private void revokeAllSessions(Long shipperId) {
        refreshSessionService.revokeAllSessions(
                AccountType.SHIPPER,
                shipperId
        );
    }

    private BusinessException tokenInvalid() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.TOKEN_INVALID
        );
    }
}
