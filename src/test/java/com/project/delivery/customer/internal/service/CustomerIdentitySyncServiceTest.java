package com.project.delivery.customer.internal.service;

import com.project.delivery.auth.api.exception.IdentityAccountNotFoundException;
import com.project.delivery.auth.api.service.IdentityAccountService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.IdentityProviderException;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.customer.internal.model.CustomerIdentitySyncState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerIdentitySyncServiceTest {

    private static final long CUSTOMER_ID = 42L;
    private static final String KEYCLOAK_USER_ID = "keycloak-user";

    @Mock
    private CustomerIdentitySyncTransactionalService syncTransactionalService;

    @Mock
    private IdentityAccountService identityAccountService;

    @Mock
    private AccessTokenRevocationService accessTokenRevocationService;

    @InjectMocks
    private CustomerIdentitySyncService service;

    @Test
    void synchronize_whenNothingIsPending_doesNothing() {
        when(syncTransactionalService.findPending(CUSTOMER_ID)).thenReturn(Optional.empty());

        service.synchronize(CUSTOMER_ID);

        verifyNoInteractions(identityAccountService, accessTokenRevocationService);
    }

    @Test
    void synchronize_whenLoginIsAllowed_enablesWithoutRevokingTokens() {
        CustomerIdentitySyncState state = pending(true);

        service.synchronize(CUSTOMER_ID);

        verifySynchronized(true);
        verify(syncTransactionalService).complete(state);
        verifyNoInteractions(accessTokenRevocationService);
    }

    @Test
    void synchronize_whenRestricted_revokesTokensBeforeAndAfterDisabling() {
        CustomerIdentitySyncState state = pending(false);

        service.synchronize(CUSTOMER_ID);

        verifySynchronized(false);
        verifyTokensRevoked(2);
        verify(syncTransactionalService).complete(state);
    }

    @Test
    void synchronize_whenKeycloakIsUnavailable_revokesTokensAndStaysPending() {
        pending(false);
        doThrow(new IdentityProviderException("down", null, true))
                .when(identityAccountService)
                .synchronizeAccess(AccountType.CUSTOMER, KEYCLOAK_USER_ID, CUSTOMER_ID, false);

        assertThrows(IdentityProviderException.class, () -> service.synchronize(CUSTOMER_ID));

        verifyTokensRevoked(1);
        verify(syncTransactionalService, never()).complete(any());
    }

    @Test
    void synchronize_whenKeycloakUserIsMissing_stopsRetrying() {
        CustomerIdentitySyncState state = pending(true);
        doThrow(new IdentityAccountNotFoundException(null))
                .when(identityAccountService)
                .synchronizeAccess(AccountType.CUSTOMER, KEYCLOAK_USER_ID, CUSTOMER_ID, true);

        service.synchronize(CUSTOMER_ID);

        verify(syncTransactionalService).complete(state);
    }

    private CustomerIdentitySyncState pending(boolean loginAllowed) {
        CustomerIdentitySyncState state =
                new CustomerIdentitySyncState(CUSTOMER_ID, KEYCLOAK_USER_ID, loginAllowed);
        when(syncTransactionalService.findPending(CUSTOMER_ID)).thenReturn(Optional.of(state));
        return state;
    }

    private void verifySynchronized(boolean loginAllowed) {
        verify(identityAccountService).synchronizeAccess(
                AccountType.CUSTOMER, KEYCLOAK_USER_ID, CUSTOMER_ID, loginAllowed
        );
    }

    private void verifyTokensRevoked(int times) {
        verify(accessTokenRevocationService, times(times)).revokeIssuedBefore(
                eq(AccountType.CUSTOMER), eq(CUSTOMER_ID), any(Instant.class)
        );
    }
}
