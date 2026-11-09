package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.util.AccountInputNormalizer;
import com.project.delivery.shipper.api.dto.request.ShipperLoginRequest;
import com.project.delivery.shipper.api.service.ShipperLoginService;
import com.project.delivery.shipper.internal.security.ShipperUserDetails;
import com.project.delivery.shipper.internal.service.ShipperLoginAccountStateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ShipperLoginServiceImpl implements ShipperLoginService {

    private final AuthenticationManager shipperAuthManager;
    private final ShipperLoginAccountStateService
            shipperLoginAccountStateService;
    private final RefreshSessionService refreshSessionService;

    public ShipperLoginServiceImpl(
            @Qualifier("shipperAuthManager")
            AuthenticationManager shipperAuthManager,
            ShipperLoginAccountStateService shipperLoginAccountStateService,
            RefreshSessionService refreshSessionService
    ) {
        this.shipperAuthManager = shipperAuthManager;
        this.shipperLoginAccountStateService =
                shipperLoginAccountStateService;
        this.refreshSessionService = refreshSessionService;
    }

    @Override
    public AuthTokenResponse login(ShipperLoginRequest request) {
        String normalizedPhoneNumber = AccountInputNormalizer.phoneNumber(
                request.phoneNumber()
        );

        Authentication authentication = authenticate(
                normalizedPhoneNumber,
                request.password()
        );

        ShipperUserDetails userDetails =
                (ShipperUserDetails) authentication.getPrincipal();

        AccountTokenData accountTokenData;

        try {
            accountTokenData = shipperLoginAccountStateService
                    .loadEligibleAccount(userDetails.getId());
        } catch (BusinessException exception) {
            refreshSessionService.revokeAllSessions(
                    AccountType.SHIPPER,
                    userDetails.getId()
            );
            throw exception;
        }

        AuthTokenResponse response = refreshSessionService.createSession(
                AccountType.SHIPPER,
                accountTokenData
        );

        log.info(
                "Shipper login completed. shipperId={}",
                userDetails.getId()
        );

        return response;
    }

    private Authentication authenticate(
            String normalizedPhoneNumber,
            String password
    ) {
        try {
            return shipperAuthManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedPhoneNumber,
                            password
                    )
            );
        } catch (DisabledException exception) {
            log.warn(
                    "Shipper login rejected. reason=ACCOUNT_INACTIVE"
            );

            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_INACTIVE
            );
        } catch (BadCredentialsException exception) {
            log.warn(
                    "Shipper login rejected. reason=BAD_CREDENTIALS"
            );

            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.BAD_CREDENTIALS
            );
        }
    }

}
