package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.dto.request.ShipperLoginRequest;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.internal.security.ShipperAuthenticationSnapshot;
import com.project.delivery.shipper.internal.security.ShipperUserDetails;
import com.project.delivery.shipper.internal.service.ShipperLoginAccountStateService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShipperLoginServiceImplTest {

    private static final Long SHIPPER_ID = 42L;
    private static final String PHONE_NUMBER = "0901234567";
    private static final String PASSWORD = "test-password";

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private ShipperLoginAccountStateService accountStateService;

    @Mock
    private RefreshSessionService refreshSessionService;

    @InjectMocks
    private ShipperLoginServiceImpl service;

    @Test
    void login_whenAccountIsEligible_createsSessionAndReturnsResponse() {
        ShipperLoginRequest request =
                new ShipperLoginRequest("  " + PHONE_NUMBER + "  ", PASSWORD);
        AccountTokenData account = new AccountTokenData(SHIPPER_ID, Set.of());
        AuthTokenResponse expected = new AuthTokenResponse("test-access", "test-refresh");
        stubSuccessfulAuthentication();
        when(accountStateService.loadEligibleAccount(SHIPPER_ID)).thenReturn(account);
        when(refreshSessionService.createSession(AccountType.SHIPPER, account))
                .thenReturn(expected);

        AuthTokenResponse response = service.login(request);

        assertSame(expected, response);
        ArgumentCaptor<Authentication> credentials = ArgumentCaptor.forClass(Authentication.class);
        InOrder order = inOrder(authenticationManager, accountStateService, refreshSessionService);
        order.verify(authenticationManager).authenticate(any(Authentication.class));
        order.verify(accountStateService).loadEligibleAccount(SHIPPER_ID);
        order.verify(refreshSessionService).createSession(AccountType.SHIPPER, account);
        verify(authenticationManager).authenticate(credentials.capture());
        verify(refreshSessionService, never()).revokeAllSessions(any(), any());
        assertEquals(PHONE_NUMBER, credentials.getValue().getPrincipal());
        assertEquals(PASSWORD, credentials.getValue().getCredentials());
    }

    @Test
    void login_whenCredentialsAreInvalid_rejectsBeforeCheckingAccountState() {
        ShipperLoginRequest request = new ShipperLoginRequest(PHONE_NUMBER, PASSWORD);
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        BusinessException failure = assertThrows(BusinessException.class, () -> service.login(request));

        assertEquals(HttpStatus.UNAUTHORIZED, failure.getHttpStatus());
        assertEquals(ErrorCode.BAD_CREDENTIALS, failure.getCode());
        verifyNoInteractions(accountStateService, refreshSessionService);
    }

    @Test
    void login_whenAccountStateIsRejected_revokesExistingSessionAndPropagatesFailure() {
        ShipperLoginRequest request = new ShipperLoginRequest(PHONE_NUMBER, PASSWORD);
        BusinessException expected = new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.ACCOUNT_BANNED);
        stubSuccessfulAuthentication();
        when(accountStateService.loadEligibleAccount(SHIPPER_ID)).thenThrow(expected);

        BusinessException failure = assertThrows(BusinessException.class, () -> service.login(request));

        assertSame(expected, failure);
        verify(refreshSessionService).revokeAllSessions(AccountType.SHIPPER, SHIPPER_ID);
        verifyNoMoreInteractions(refreshSessionService);
    }

    @Test
    void login_whenAuthenticationReportsInactiveAccount_rejectsBeforeCheckingAccountState() {
        ShipperLoginRequest request = new ShipperLoginRequest(PHONE_NUMBER, PASSWORD);
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new DisabledException("Account is inactive"));

        BusinessException failure = assertThrows(BusinessException.class, () -> service.login(request));

        assertEquals(HttpStatus.FORBIDDEN, failure.getHttpStatus());
        assertEquals(ErrorCode.ACCOUNT_INACTIVE, failure.getCode());
        verifyNoInteractions(accountStateService, refreshSessionService);
    }

    private void stubSuccessfulAuthentication() {
        ShipperUserDetails principal = new ShipperUserDetails(
                new ShipperAuthenticationSnapshot(SHIPPER_ID, PHONE_NUMBER, "encoded-password", "Test Shipper", ShipperAccessStatus.ACTIVE)
        );
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(UsernamePasswordAuthenticationToken.authenticated(
                        principal, null, principal.getAuthorities()
                ));
    }
}
