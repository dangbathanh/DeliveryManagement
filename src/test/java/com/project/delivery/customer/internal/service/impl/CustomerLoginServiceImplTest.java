package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.api.dto.request.CustomerLoginRequest;
import com.project.delivery.customer.internal.security.CustomerAuthenticationSnapshot;
import com.project.delivery.customer.internal.security.CustomerUserDetails;
import com.project.delivery.customer.internal.service.CustomerLoginAccountStateService;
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
class CustomerLoginServiceImplTest {

    private static final Long CUSTOMER_ID = 42L;
    private static final String EMAIL = "customer@example.com";
    private static final String PASSWORD = "test-password";

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private CustomerLoginAccountStateService accountStateService;

    @Mock
    private RefreshSessionService refreshSessionService;

    @InjectMocks
    private CustomerLoginServiceImpl service;

    @Test
    void login_whenAccountIsEligible_createsSessionAndReturnsResponse() {
        CustomerLoginRequest request =
                new CustomerLoginRequest("  CUSTOMER@Example.com  ", PASSWORD);
        AccountTokenData account = new AccountTokenData(CUSTOMER_ID, Set.of());
        AuthTokenResponse expected = new AuthTokenResponse("test-access", "test-refresh");
        stubSuccessfulAuthentication();
        when(accountStateService.loadEligibleAccount(CUSTOMER_ID)).thenReturn(account);
        when(refreshSessionService.createSession(AccountType.CUSTOMER, account))
                .thenReturn(expected);

        AuthTokenResponse response = service.login(request);

        assertSame(expected, response);
        ArgumentCaptor<Authentication> credentials = ArgumentCaptor.forClass(Authentication.class);
        InOrder order = inOrder(authenticationManager, accountStateService, refreshSessionService);
        order.verify(authenticationManager).authenticate(any(Authentication.class));
        order.verify(accountStateService).loadEligibleAccount(CUSTOMER_ID);
        order.verify(refreshSessionService).createSession(AccountType.CUSTOMER, account);
        verify(authenticationManager).authenticate(credentials.capture());
        verify(refreshSessionService, never()).revokeAllSessions(any(), any());
        assertEquals(EMAIL, credentials.getValue().getPrincipal());
        assertEquals(PASSWORD, credentials.getValue().getCredentials());
    }

    @Test
    void login_whenCredentialsAreInvalid_rejectsBeforeCheckingAccountState() {
        CustomerLoginRequest request = new CustomerLoginRequest(EMAIL, PASSWORD);
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        BusinessException failure = assertThrows(BusinessException.class, () -> service.login(request));

        assertEquals(HttpStatus.UNAUTHORIZED, failure.getHttpStatus());
        assertEquals(ErrorCode.BAD_CREDENTIALS, failure.getCode());
        verifyNoInteractions(accountStateService, refreshSessionService);
    }

    @Test
    void login_whenAccountStateIsRejected_revokesExistingSessionAndPropagatesFailure() {
        CustomerLoginRequest request = new CustomerLoginRequest(EMAIL, PASSWORD);
        BusinessException expected = new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.ACCOUNT_BANNED);
        stubSuccessfulAuthentication();
        when(accountStateService.loadEligibleAccount(CUSTOMER_ID)).thenThrow(expected);

        BusinessException failure = assertThrows(BusinessException.class, () -> service.login(request));

        assertSame(expected, failure);
        verify(refreshSessionService).revokeAllSessions(AccountType.CUSTOMER, CUSTOMER_ID);
        verifyNoMoreInteractions(refreshSessionService);
    }

    private void stubSuccessfulAuthentication() {
        CustomerUserDetails principal = new CustomerUserDetails(
                new CustomerAuthenticationSnapshot(CUSTOMER_ID, EMAIL, "encoded-password", AccountStatus.ACTIVE)
        );
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(UsernamePasswordAuthenticationToken.authenticated(
                        principal, null, principal.getAuthorities()
                ));
    }
}
