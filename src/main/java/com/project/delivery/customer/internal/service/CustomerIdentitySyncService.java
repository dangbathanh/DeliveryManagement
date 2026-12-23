package com.project.delivery.customer.internal.service;

import com.project.delivery.auth.api.exception.IdentityAccountNotFoundException;
import com.project.delivery.auth.api.service.IdentityAccountService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.customer.internal.model.CustomerIdentitySyncState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerIdentitySyncService {

    private final CustomerIdentitySyncTransactionalService syncTransactionalService;
    private final IdentityAccountService identityAccountService;
    private final AccessTokenRevocationService accessTokenRevocationService;

    public void synchronize(Long customerId) {
        syncTransactionalService.findPending(customerId).ifPresent(this::apply);
    }

    private void apply(CustomerIdentitySyncState state) {
        revokeAccessTokensIfRestricted(state);

        try {
            identityAccountService.synchronizeAccess(
                    AccountType.CUSTOMER,
                    state.keycloakUserId(),
                    state.customerId(),
                    state.loginAllowed()
            );
            log.info(
                    "Customer access synchronized to Keycloak. customerId={}, loginAllowed={}",
                    state.customerId(),
                    state.loginAllowed()
            );
        } catch (IdentityAccountNotFoundException exception) {
            log.error(
                    "Customer has no Keycloak user and cannot log in. customerId={}, keycloakUserId={}",
                    state.customerId(),
                    state.keycloakUserId()
            );
        }

        revokeAccessTokensIfRestricted(state);
        syncTransactionalService.complete(state);
    }

    private void revokeAccessTokensIfRestricted(CustomerIdentitySyncState state) {
        if (state.loginAllowed()) {
            return;
        }

        accessTokenRevocationService.revokeIssuedBefore(
                AccountType.CUSTOMER,
                state.customerId(),
                Instant.now()
        );
    }
}
