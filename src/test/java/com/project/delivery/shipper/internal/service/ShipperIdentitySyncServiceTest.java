package com.project.delivery.shipper.internal.service;

import com.project.delivery.auth.api.exception.IdentityAccountNotFoundException;
import com.project.delivery.auth.api.service.IdentityAccountService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.IdentityProviderException;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.shipper.internal.model.ShipperIdentitySyncState;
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
class ShipperIdentitySyncServiceTest {

    private static final long SHIPPER_ID = 42L;
    private static final String KEYCLOAK_USER_ID = "keycloak-user";

    @Mock
    private ShipperIdentitySyncTransactionalService syncTransactionalService;

    @Mock
    private IdentityAccountService identityAccountService;

    @Mock
    private AccessTokenRevocationService accessTokenRevocationService;

    @InjectMocks
    private ShipperIdentitySyncService service;

    @Test
    void synchronize_whenNothingIsPending_doesNothing() {
        when(syncTransactionalService.findPending(SHIPPER_ID)).thenReturn(Optional.empty());

        service.synchronize(SHIPPER_ID);

        verifyNoInteractions(identityAccountService, accessTokenRevocationService);
    }

    @Test
    void synchronize_whenLoginIsAllowed_enablesWithoutRevokingTokens() {
        ShipperIdentitySyncState state = pending(true);

        service.synchronize(SHIPPER_ID);

        verifySynchronized(true);
        verify(syncTransactionalService).complete(state);
        verifyNoInteractions(accessTokenRevocationService);
    }

    @Test
    void synchronize_whenRestricted_revokesTokensBeforeAndAfterDisabling() {
        ShipperIdentitySyncState state = pending(false);

        service.synchronize(SHIPPER_ID);

        verifySynchronized(false);
        verifyTokensRevoked(2);
        verify(syncTransactionalService).complete(state);
    }

    @Test
    void synchronize_whenKeycloakIsUnavailable_revokesTokensAndStaysPending() {
        pending(false);
        doThrow(new IdentityProviderException("down", null, true))
                .when(identityAccountService)
                .synchronizeAccess(AccountType.SHIPPER, KEYCLOAK_USER_ID, SHIPPER_ID, false);

        assertThrows(IdentityProviderException.class, () -> service.synchronize(SHIPPER_ID));

        verifyTokensRevoked(1);
        verify(syncTransactionalService, never()).complete(any());
    }

    @Test
    void synchronize_whenKeycloakUserIsMissing_stopsRetrying() {
        ShipperIdentitySyncState state = pending(true);
        doThrow(new IdentityAccountNotFoundException(null))
                .when(identityAccountService)
                .synchronizeAccess(AccountType.SHIPPER, KEYCLOAK_USER_ID, SHIPPER_ID, true);

        service.synchronize(SHIPPER_ID);

        verify(syncTransactionalService).complete(state);
    }

    private ShipperIdentitySyncState pending(boolean loginAllowed) {
        ShipperIdentitySyncState state =
                new ShipperIdentitySyncState(SHIPPER_ID, KEYCLOAK_USER_ID, loginAllowed);
        when(syncTransactionalService.findPending(SHIPPER_ID)).thenReturn(Optional.of(state));
        return state;
    }

    private void verifySynchronized(boolean loginAllowed) {
        verify(identityAccountService).synchronizeAccess(
                AccountType.SHIPPER, KEYCLOAK_USER_ID, SHIPPER_ID, loginAllowed
        );
    }

    private void verifyTokensRevoked(int times) {
        verify(accessTokenRevocationService, times(times)).revokeIssuedBefore(
                eq(AccountType.SHIPPER), eq(SHIPPER_ID), any(Instant.class)
        );
    }
}
