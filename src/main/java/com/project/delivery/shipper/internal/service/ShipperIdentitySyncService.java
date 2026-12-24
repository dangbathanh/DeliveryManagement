package com.project.delivery.shipper.internal.service;

import com.project.delivery.auth.api.exception.IdentityAccountNotFoundException;
import com.project.delivery.auth.api.service.IdentityAccountService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.shipper.internal.model.ShipperIdentitySyncState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperIdentitySyncService {

    private final ShipperIdentitySyncTransactionalService syncTransactionalService;
    private final IdentityAccountService identityAccountService;
    private final AccessTokenRevocationService accessTokenRevocationService;

    public void synchronize(Long shipperId) {
        syncTransactionalService.findPending(shipperId).ifPresent(this::apply);
    }

    private void apply(ShipperIdentitySyncState state) {
        revokeAccessTokensIfRestricted(state);

        try {
            identityAccountService.synchronizeAccess(
                    AccountType.SHIPPER,
                    state.keycloakUserId(),
                    state.shipperId(),
                    state.loginAllowed()
            );
            log.info(
                    "Shipper access synchronized to Keycloak. shipperId={}, loginAllowed={}",
                    state.shipperId(),
                    state.loginAllowed()
            );
        } catch (IdentityAccountNotFoundException exception) {
            log.error(
                    "Shipper has no Keycloak user and cannot log in. shipperId={}, keycloakUserId={}",
                    state.shipperId(),
                    state.keycloakUserId()
            );
        }

        revokeAccessTokensIfRestricted(state);
        syncTransactionalService.complete(state);
    }

    private void revokeAccessTokensIfRestricted(ShipperIdentitySyncState state) {
        if (state.loginAllowed()) {
            return;
        }

        accessTokenRevocationService.revokeIssuedBefore(
                AccountType.SHIPPER,
                state.shipperId(),
                Instant.now()
        );
    }
}
