package com.project.delivery.auth.internal.service;

import com.project.delivery.auth.api.exception.IdentityAccountConflictException;
import com.project.delivery.auth.api.exception.IdentityAccountNotFoundException;
import com.project.delivery.auth.api.exception.IdentityAccountRejectedException;
import com.project.delivery.auth.api.model.CreateIdentityAccountCommand;
import com.project.delivery.auth.api.model.IdentityAccountConflictReason;
import com.project.delivery.auth.api.service.IdentityAccountService;
import com.project.delivery.auth.internal.client.KeycloakAdminClient;
import com.project.delivery.auth.internal.client.KeycloakUser;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.IdentityProviderException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class KeycloakIdentityAccountService implements IdentityAccountService {

    private static final Duration ABANDONED_ACCOUNT_MIN_AGE = Duration.ofMinutes(2);

    private final KeycloakAdminClient keycloakAdminClient;

    @Override
    public String createDisabledAccount(CreateIdentityAccountCommand command) {
        try {
            return createUser(command);
        } catch (HttpClientErrorException.Conflict exception) {
            deleteAbandonedAccounts(command);
        }

        try {
            return createUser(command);
        } catch (HttpClientErrorException.Conflict exception) {
            throw new IdentityAccountConflictException(
                    IdentityAccountConflictReason.REGISTRATION_IN_PROGRESS
            );
        }
    }

    @Override
    public void deleteAccount(AccountType accountType, String identityUserId) {
        try {
            keycloakAdminClient.deleteUser(accountType, identityUserId);
        } catch (HttpClientErrorException.NotFound exception) {
            log.info(
                    "Keycloak user was already deleted. accountType={}, identityUserId={}",
                    accountType,
                    identityUserId
            );
        } catch (HttpClientErrorException exception) {
            throw unexpectedRejection(exception);
        }
    }

    @Override
    public void synchronizeAccess(
            AccountType accountType,
            String identityUserId,
            Long accountId,
            boolean loginAllowed
    ) {
        try {
            Map<String, Object> representation = new LinkedHashMap<>(
                    keycloakAdminClient.getRepresentation(accountType, identityUserId)
            );
            representation.put("enabled", loginAllowed);
            representation.put("attributes", withAccountId(representation.get("attributes"), accountId));

            keycloakAdminClient.updateUser(accountType, identityUserId, representation);

            if (!loginAllowed) {
                keycloakAdminClient.logoutUser(accountType, identityUserId);
            }
        } catch (HttpClientErrorException.NotFound exception) {
            throw new IdentityAccountNotFoundException(exception);
        } catch (HttpClientErrorException exception) {
            throw unexpectedRejection(exception);
        }
    }

    private String createUser(CreateIdentityAccountCommand command) {
        Map<String, Object> representation = Map.of(
                "username", command.username(),
                "email", command.email(),
                "emailVerified", true,
                "enabled", false,
                "credentials", List.of(Map.of(
                        "type", "password",
                        "value", command.password(),
                        "temporary", false
                ))
        );

        try {
            return keycloakAdminClient.createUser(command.accountType(), representation);
        } catch (HttpClientErrorException.BadRequest exception) {
            log.warn(
                    "Keycloak rejected the account data. accountType={}, response={}",
                    command.accountType(),
                    exception.getResponseBodyAsString()
            );
            throw new IdentityAccountRejectedException(exception);
        }
    }

    private void deleteAbandonedAccounts(CreateIdentityAccountCommand command) {
        AccountType accountType = command.accountType();
        Set<String> abandonedUserIds = new LinkedHashSet<>();

        for (KeycloakUser user : keycloakAdminClient.findByUsername(accountType, command.username())) {
            requireAbandoned(user, IdentityAccountConflictReason.USERNAME_EXISTS);
            abandonedUserIds.add(user.id());
        }

        for (KeycloakUser user : keycloakAdminClient.findByEmail(accountType, command.email())) {
            requireAbandoned(user, IdentityAccountConflictReason.EMAIL_EXISTS);
            abandonedUserIds.add(user.id());
        }

        for (String userId : abandonedUserIds) {
            deleteAccount(accountType, userId);
            log.warn(
                    "Deleted an abandoned Keycloak registration. accountType={}, identityUserId={}",
                    accountType,
                    userId
            );
        }
    }

    private void requireAbandoned(KeycloakUser user, IdentityAccountConflictReason reason) {
        if (user.enabled() || user.isLinkedToAccount() || user.createdTimestamp() == null) {
            throw new IdentityAccountConflictException(reason);
        }

        Instant createdAt = Instant.ofEpochMilli(user.createdTimestamp());

        if (createdAt.plus(ABANDONED_ACCOUNT_MIN_AGE).isAfter(Instant.now())) {
            throw new IdentityAccountConflictException(
                    IdentityAccountConflictReason.REGISTRATION_IN_PROGRESS
            );
        }
    }

    private Map<String, Object> withAccountId(Object currentAttributes, Long accountId) {
        Map<String, Object> attributes = new LinkedHashMap<>();

        if (currentAttributes instanceof Map<?, ?> current) {
            current.forEach((name, value) -> attributes.put(String.valueOf(name), value));
        }

        attributes.put(KeycloakUser.ACCOUNT_ID_ATTRIBUTE, List.of(String.valueOf(accountId)));
        return attributes;
    }

    private IdentityProviderException unexpectedRejection(HttpClientErrorException exception) {
        return new IdentityProviderException(
                "Keycloak rejected an account operation",
                exception,
                false
        );
    }
}
