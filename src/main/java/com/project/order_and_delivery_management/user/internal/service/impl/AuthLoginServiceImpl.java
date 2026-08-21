package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.user.api.dto.request.AdminLoginRequest;
import com.project.order_and_delivery_management.user.api.dto.request.CustomerLoginRequest;
import com.project.order_and_delivery_management.user.api.dto.request.ShipperLoginRequest;
import com.project.order_and_delivery_management.user.api.dto.response.AuthTokenResponse;
import com.project.order_and_delivery_management.user.api.service.AuthLoginService;
import com.project.order_and_delivery_management.user.api.service.AuthTokenService;
import com.project.order_and_delivery_management.user.internal.security.AdminAccountUserDetails;
import com.project.order_and_delivery_management.user.internal.security.CustomerUserDetails;
import com.project.order_and_delivery_management.user.internal.security.ShipperUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthLoginServiceImpl implements AuthLoginService {

    @Qualifier("customerAuthManager")
    private final AuthenticationManager customerAuthManager;

    @Qualifier("shipperAuthManager")
    private final AuthenticationManager shipperAuthManager;

    @Qualifier("adminAuthManager")
    private final AuthenticationManager adminAuthManager;

    private final AuthTokenService authTokenService;

    @Override
    public AuthTokenResponse loginCustomer(CustomerLoginRequest request) {
        Authentication authentication = authenticate(
                customerAuthManager,
                request.email(),
                request.password(),
                AuthDomain.CUSTOMER
        );

        CustomerUserDetails userDetails = (CustomerUserDetails) authentication.getPrincipal();

        rejectIfRestricted(
                AuthDomain.CUSTOMER,
                userDetails.getId(),
                userDetails.getAccountStatus()
        );

        AuthTokenResponse response = authTokenService.createSession(
                AuthDomain.CUSTOMER,
                userDetails.getId(),
                Set.of(),
                userDetails.getAccountStatus().name()
        );

        log.info(
                "Customer login completed. customerId={}",
                userDetails.getId()
        );

        return response;
    }

    @Override
    public AuthTokenResponse loginShipper(
            ShipperLoginRequest request
    ) {
        Authentication authentication = authenticate(
                shipperAuthManager,
                request.phoneNumber(),
                request.password(),
                AuthDomain.SHIPPER
        );

        ShipperUserDetails userDetails = (ShipperUserDetails) authentication.getPrincipal();

        rejectIfRestricted(
                AuthDomain.SHIPPER,
                userDetails.getId(),
                userDetails.getAccountStatus()
        );

        AuthTokenResponse response = authTokenService.createSession(
                AuthDomain.SHIPPER,
                userDetails.getId(),
                Set.of(),
                userDetails.getAccountStatus().name()
        );

        log.info(
                "Shipper login completed. shipperId={}, accountStatus={}",
                userDetails.getId(),
                userDetails.getAccountStatus()
        );

        return response;
    }

    @Override
    public AuthTokenResponse loginAdmin(
            AdminLoginRequest request
    ) {
        Authentication authentication = authenticate(
                adminAuthManager,
                request.email(),
                request.password(),
                AuthDomain.ADMIN
        );

        AdminAccountUserDetails userDetails =
                (AdminAccountUserDetails) authentication.getPrincipal();

        AuthTokenResponse response =
                authTokenService.createSession(
                        AuthDomain.ADMIN,
                        userDetails.getId(),
                        userDetails.getRoles(),
                        AccountStatus.ACTIVE.name()
                );

        log.info(
                "Admin login completed. adminId={}, roleCount={}",
                userDetails.getId(),
                userDetails.getRoles().size()
        );

        return response;
    }

    private Authentication authenticate(
            AuthenticationManager authenticationManager,
            String username,
            String password,
            AuthDomain domain
    ) {
        try {
            return authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            username,
                            password
                    )
            );
        } catch (DisabledException exception) {
            log.warn(
                    "Login rejected. domain={}, reason=ACCOUNT_INACTIVE",
                    domain
            );

            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_INACTIVE
            );
        } catch (BadCredentialsException exception) {
            log.warn(
                    "Login rejected. domain={}, reason=BAD_CREDENTIALS",
                    domain
            );

            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.BAD_CREDENTIALS
            );
        }
    }

    private void rejectIfRestricted(AuthDomain domain, Long accountId, AccountStatus status) {
        if (status == AccountStatus.SUSPENDED) {
            log.warn("Login rejected. domain={}, accountId={}, reason=ACCOUNT_SUSPENDED", domain, accountId);
            throw new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.ACCOUNT_SUSPENDED);
        }

        if (status == AccountStatus.BANNED) {
            log.warn("Login rejected. domain={}, accountId={}, reason=ACCOUNT_BANNED", domain, accountId);
            throw new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.ACCOUNT_BANNED);
        }
    }

}