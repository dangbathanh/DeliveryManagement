package com.project.delivery.auth.internal.client;

import com.project.delivery.core.config.KeycloakProperties;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.IdentityProviderException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Component
public class KeycloakAdminClient {

    private static final String USERS_PATH = "/admin/realms/{realm}/users";
    private static final String USER_PATH = USERS_PATH + "/{userId}";
    private static final ParameterizedTypeReference<List<KeycloakUser>> USER_LIST_TYPE =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<Map<String, Object>> REPRESENTATION_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient keycloakRestClient;
    private final KeycloakProperties keycloakProperties;
    private final KeycloakServiceAccountTokenProvider tokenProvider;

    public KeycloakAdminClient(
            @Qualifier("keycloakRestClient") RestClient keycloakRestClient,
            KeycloakProperties keycloakProperties,
            KeycloakServiceAccountTokenProvider tokenProvider
    ) {
        this.keycloakRestClient = keycloakRestClient;
        this.keycloakProperties = keycloakProperties;
        this.tokenProvider = tokenProvider;
    }

    public String createUser(AccountType accountType, Map<String, Object> representation) {
        URI location = execute(accountType, token -> keycloakRestClient.post()
                .uri(USERS_PATH, realm(accountType))
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(representation)
                .retrieve()
                .toBodilessEntity()
                .getHeaders()
                .getLocation());

        if (location == null) {
            throw new IdentityProviderException(
                    "Keycloak did not return the created user location",
                    null,
                    false
            );
        }

        String path = location.getPath();
        return path.substring(path.lastIndexOf('/') + 1);
    }

    public List<KeycloakUser> findByUsername(AccountType accountType, String username) {
        return findUsers(accountType, "username", username);
    }

    public List<KeycloakUser> findByEmail(AccountType accountType, String email) {
        return findUsers(accountType, "email", email);
    }

    public Map<String, Object> getRepresentation(AccountType accountType, String userId) {
        Map<String, Object> representation = execute(accountType, token -> keycloakRestClient.get()
                .uri(USER_PATH, realm(accountType), userId)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(REPRESENTATION_TYPE));

        if (representation == null) {
            throw new IdentityProviderException(
                    "Keycloak returned an empty user representation",
                    null,
                    false
            );
        }

        return representation;
    }

    public void updateUser(
            AccountType accountType,
            String userId,
            Map<String, Object> representation
    ) {
        execute(accountType, token -> keycloakRestClient.put()
                .uri(USER_PATH, realm(accountType), userId)
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(representation)
                .retrieve()
                .toBodilessEntity());
    }

    public void logoutUser(AccountType accountType, String userId) {
        execute(accountType, token -> keycloakRestClient.post()
                .uri(USER_PATH + "/logout", realm(accountType), userId)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .toBodilessEntity());
    }

    public void deleteUser(AccountType accountType, String userId) {
        execute(accountType, token -> keycloakRestClient.delete()
                .uri(USER_PATH, realm(accountType), userId)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .toBodilessEntity());
    }

    private List<KeycloakUser> findUsers(AccountType accountType, String field, String value) {
        List<KeycloakUser> users = execute(accountType, token -> keycloakRestClient.get()
                .uri(
                        USERS_PATH + "?" + field + "={value}&exact=true&briefRepresentation=false",
                        realm(accountType),
                        value
                )
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(USER_LIST_TYPE));

        return users == null ? List.of() : users;
    }

    private <T> T execute(AccountType accountType, Function<String, T> request) {
        try {
            return executeWithFreshToken(accountType, request);
        } catch (HttpClientErrorException.BadRequest
                 | HttpClientErrorException.NotFound
                 | HttpClientErrorException.Conflict exception) {
            throw exception;
        } catch (HttpServerErrorException.BadGateway
                 | HttpServerErrorException.ServiceUnavailable
                 | HttpServerErrorException.GatewayTimeout exception) {
            throw IdentityProviderException.fromResponse("Keycloak is unavailable", exception, true);
        } catch (ResourceAccessException exception) {
            throw new IdentityProviderException("Keycloak is unavailable", exception, true);
        } catch (RestClientResponseException exception) {
            throw IdentityProviderException.fromResponse("Keycloak admin request failed", exception, false);
        } catch (RestClientException exception) {
            throw new IdentityProviderException("Keycloak admin request failed", exception, false);
        }
    }

    private <T> T executeWithFreshToken(AccountType accountType, Function<String, T> request) {
        try {
            return request.apply(tokenProvider.getToken(accountType));
        } catch (HttpClientErrorException.Unauthorized exception) {
            tokenProvider.evict(accountType);
            return request.apply(tokenProvider.getToken(accountType));
        }
    }

    private String realm(AccountType accountType) {
        return keycloakProperties.realm(accountType);
    }
}
