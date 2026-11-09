package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.util.AccountInputNormalizer;
import com.project.delivery.customer.api.dto.request.CustomerLoginRequest;
import com.project.delivery.customer.api.service.CustomerLoginService;
import com.project.delivery.customer.internal.security.CustomerUserDetails;
import com.project.delivery.customer.internal.service.CustomerLoginAccountStateService;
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
public class CustomerLoginServiceImpl implements CustomerLoginService {

    private final AuthenticationManager customerAuthManager;
    private final CustomerLoginAccountStateService
            customerLoginAccountStateService;
    private final RefreshSessionService refreshSessionService;

    public CustomerLoginServiceImpl(
            @Qualifier("customerAuthManager")
            AuthenticationManager customerAuthManager,
            CustomerLoginAccountStateService customerLoginAccountStateService,
            RefreshSessionService refreshSessionService
    ) {
        this.customerAuthManager = customerAuthManager;
        this.customerLoginAccountStateService =
                customerLoginAccountStateService;
        this.refreshSessionService = refreshSessionService;
    }

    @Override
    public AuthTokenResponse login(CustomerLoginRequest request) {
        String normalizedEmail = AccountInputNormalizer.email(request.email());

        Authentication authentication = authenticate(
                normalizedEmail,
                request.password()
        );

        CustomerUserDetails userDetails =
                (CustomerUserDetails) authentication.getPrincipal();

        AccountTokenData accountTokenData;

        try {
            accountTokenData = customerLoginAccountStateService
                    .loadEligibleAccount(userDetails.getId());
        } catch (BusinessException exception) {
            refreshSessionService.revokeAllSessions(
                    AccountType.CUSTOMER,
                    userDetails.getId()
            );
            throw exception;
        }

        AuthTokenResponse response = refreshSessionService.createSession(
                AccountType.CUSTOMER,
                accountTokenData
        );

        log.info(
                "Customer login completed. customerId={}",
                userDetails.getId()
        );

        return response;
    }

    private Authentication authenticate(
            String normalizedEmail,
            String password
    ) {
        try {
            return customerAuthManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedEmail,
                            password
                    )
            );
        } catch (DisabledException exception) {
            log.warn(
                    "Customer login rejected. reason=ACCOUNT_INACTIVE"
            );

            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_INACTIVE
            );
        } catch (BadCredentialsException exception) {
            log.warn(
                    "Customer login rejected. reason=BAD_CREDENTIALS"
            );

            throw new BusinessException(
                    HttpStatus.UNAUTHORIZED,
                    ErrorCode.BAD_CREDENTIALS
            );
        }
    }

}
