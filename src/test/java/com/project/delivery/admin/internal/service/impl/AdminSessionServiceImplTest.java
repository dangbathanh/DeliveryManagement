package com.project.delivery.admin.internal.service.impl;

import com.project.delivery.admin.internal.entity.AdminAccount;
import com.project.delivery.admin.internal.entity.AdminRole;
import com.project.delivery.admin.internal.repository.AdminAccountRepository;
import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminSessionServiceImplTest {

    private static final Long ADMIN_ID = 42L;

    @Mock
    private AdminAccountRepository adminAccountRepository;

    @Mock
    private RefreshSessionService refreshSessionService;

    @InjectMocks
    private AdminSessionServiceImpl service;

    @Test
    void create_whenAccountIsActive_usesRolesFromCurrentAccount() {
        AdminAccount admin = AdminAccount.builder()
                .isActive(true)
                .roles(Set.of(AdminRole.builder().code("MANAGER").build()))
                .build();
        admin.setId(ADMIN_ID);
        when(adminAccountRepository.findByIdForUpdate(ADMIN_ID)).thenReturn(Optional.of(admin));
        AccountTokenData account = new AccountTokenData(ADMIN_ID, Set.of("MANAGER"));
        AuthTokenResponse expected = new AuthTokenResponse("test-access", "test-refresh");
        when(refreshSessionService.createSession(AccountType.ADMIN, account)).thenReturn(expected);

        AuthTokenResponse response = service.create(ADMIN_ID);

        assertSame(expected, response);
        verify(adminAccountRepository).findByIdForUpdate(ADMIN_ID);
        verify(refreshSessionService).createSession(AccountType.ADMIN, account);
    }

    @Test
    void create_whenAccountHasBecomeInactive_revokesExistingSessionAndRejectsLogin() {
        AdminAccount admin = AdminAccount.builder().isActive(false).build();
        admin.setId(ADMIN_ID);
        when(adminAccountRepository.findByIdForUpdate(ADMIN_ID)).thenReturn(Optional.of(admin));

        BusinessException failure = assertThrows(BusinessException.class, () -> service.create(ADMIN_ID));

        assertEquals(HttpStatus.FORBIDDEN, failure.getHttpStatus());
        assertEquals(ErrorCode.ACCOUNT_INACTIVE, failure.getCode());
        verify(refreshSessionService).revokeAllSessions(AccountType.ADMIN, ADMIN_ID);
        verifyNoMoreInteractions(refreshSessionService);
    }

    @Test
    void create_whenAccountIsMissing_revokesExistingSessionAndRejectsLogin() {
        when(adminAccountRepository.findByIdForUpdate(ADMIN_ID)).thenReturn(Optional.empty());

        BusinessException failure = assertThrows(BusinessException.class, () -> service.create(ADMIN_ID));

        assertEquals(HttpStatus.UNAUTHORIZED, failure.getHttpStatus());
        assertEquals(ErrorCode.TOKEN_INVALID, failure.getCode());
        verify(refreshSessionService).revokeAllSessions(AccountType.ADMIN, ADMIN_ID);
        verifyNoMoreInteractions(refreshSessionService);
    }
}
