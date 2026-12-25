package com.project.delivery.admin.internal.service.impl;

import com.project.delivery.admin.api.dto.request.AdminLoginRequest;
import com.project.delivery.admin.api.service.AdminSessionService;
import com.project.delivery.admin.internal.security.AdminAccountUserDetails;
import com.project.delivery.admin.internal.security.AdminAuthenticationSnapshot;
import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminLoginServiceImplTest {

    private static final Long ADMIN_ID = 42L;
    private static final String EMAIL = "admin@example.com";
    private static final String PASSWORD = "test-password";

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private AdminSessionService adminSessionService;

    @InjectMocks
    private AdminLoginServiceImpl service;

    @Test
    void login_whenCredentialsAreValid_createsSessionForAuthenticatedAdmin() {
        AdminLoginRequest request = new AdminLoginRequest(EMAIL, PASSWORD);
        AdminAccountUserDetails principal = new AdminAccountUserDetails(
                new AdminAuthenticationSnapshot(ADMIN_ID, EMAIL, "encoded-password", Set.of("MANAGER"), true)
        );
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(UsernamePasswordAuthenticationToken.authenticated(
                        principal, null, principal.getAuthorities()
                ));
        AuthTokenResponse expected = new AuthTokenResponse("test-access", "test-refresh");
        when(adminSessionService.create(ADMIN_ID)).thenReturn(expected);

        AuthTokenResponse response = service.login(request);

        assertSame(expected, response);
        InOrder order = inOrder(authenticationManager, adminSessionService);
        order.verify(authenticationManager).authenticate(any(Authentication.class));
        order.verify(adminSessionService).create(ADMIN_ID);
        ArgumentCaptor<Authentication> credentials = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(credentials.capture());
        assertEquals(EMAIL, credentials.getValue().getPrincipal());
        assertEquals(PASSWORD, credentials.getValue().getCredentials());
    }

    @Test
    void login_whenCredentialsAreInvalid_rejectsWithoutCreatingSession() {
        AdminLoginRequest request = new AdminLoginRequest(EMAIL, PASSWORD);
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        BusinessException failure = assertThrows(BusinessException.class, () -> service.login(request));

        assertEquals(HttpStatus.UNAUTHORIZED, failure.getHttpStatus());
        assertEquals(ErrorCode.BAD_CREDENTIALS, failure.getCode());
        verifyNoInteractions(adminSessionService);
    }

    @Test
    void login_whenAccountIsDisabled_rejectsWithoutCreatingSession() {
        AdminLoginRequest request = new AdminLoginRequest(EMAIL, PASSWORD);
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new DisabledException("Account is inactive"));

        BusinessException failure = assertThrows(BusinessException.class, () -> service.login(request));

        assertEquals(HttpStatus.FORBIDDEN, failure.getHttpStatus());
        assertEquals(ErrorCode.ACCOUNT_INACTIVE, failure.getCode());
        verifyNoInteractions(adminSessionService);
    }
}
