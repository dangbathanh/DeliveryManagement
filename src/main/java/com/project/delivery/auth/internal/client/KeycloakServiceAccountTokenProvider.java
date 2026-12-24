package com.project.delivery.auth.internal.client;

import com.project.delivery.auth.internal.config.KeycloakBackendClientProperties;
import com.project.delivery.core.config.KeycloakProperties;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.IdentityProviderException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class KeycloakServiceAccountTokenProvider {

    private static final String TOKEN_PATH = "/realms/{realm}/protocol/openid-connect/token";
    private static final Duration EXPIRY_MARGIN = Duration.ofSeconds(30);

    private final RestClient keycloakRestClient;
    private final KeycloakProperties keycloakProperties;
    private final KeycloakBackendClientProperties backendClientProperties;
    private final Map<AccountType, CachedToken> tokens = new ConcurrentHashMap<>();

    public KeycloakServiceAccountTokenProvider(
            @Qualifier("keycloakRestClient") RestClient keycloakRestClient,
            KeycloakProperties keycloakProperties,
            KeycloakBackendClientProperties backendClientProperties
    ) {
        this.keycloakRestClient = keycloakRestClient;
        this.keycloakProperties = keycloakProperties;
        this.backendClientProperties = backendClientProperties;
    }

    public String getToken(AccountType accountType) {
        CachedToken cached = tokens.get(accountType);

        if (cached != null && Instant.now().isBefore(cached.usableUntil())) {
            return cached.value();
        }

        CachedToken requested = requestToken(accountType);
        tokens.put(accountType, requested);
        return requested.value();
    }

    public void evict(AccountType accountType) {
        tokens.remove(accountType);
    }

    private CachedToken requestToken(AccountType accountType) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", backendClientProperties.getClientId());
        form.add("client_secret", backendClientProperties.getClientSecret());

        Instant requestedAt = Instant.now();
        final KeycloakTokenResponse response;

        try {
            response = keycloakRestClient.post()
                    .uri(TOKEN_PATH, keycloakProperties.realm(accountType))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(KeycloakTokenResponse.class);
        } catch (RestClientResponseException exception) {
            throw IdentityProviderException.fromResponse(
                    "Keycloak service account token request failed",
                    exception,
                    true
            );
        } catch (RestClientException exception) {
            throw new IdentityProviderException(
                    "Keycloak service account token request failed",
                    exception,
                    true
            );
        }

        if (response == null || response.accessToken() == null) {
            throw new IdentityProviderException(
                    "Keycloak service account token response is empty",
                    null,
                    true
            );
        }

        return new CachedToken(
                response.accessToken(),
                requestedAt.plusSeconds(response.expiresInSeconds()).minus(EXPIRY_MARGIN)
        );
    }

    private record CachedToken(String value, Instant usableUntil) {
    }
}
