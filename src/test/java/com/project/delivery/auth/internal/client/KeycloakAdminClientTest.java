package com.project.delivery.auth.internal.client;

import com.project.delivery.auth.internal.config.KeycloakBackendClientProperties;
import com.project.delivery.core.config.KeycloakProperties;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.IdentityProviderException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class KeycloakAdminClientTest {

    private static final String BASE_URL = "http://keycloak.test";
    private static final String TOKEN_URL =
            BASE_URL + "/realms/delivery-customer/protocol/openid-connect/token";
    private static final String USERS_URL = BASE_URL + "/admin/realms/delivery-customer/users";
    private static final String USER_ID = "0b7c1e0e-6a0f-4c55-9d55-8a3f5c1f0a11";

    private MockRestServiceServer server;
    private KeycloakAdminClient client;

    @BeforeEach
    void setUp() {
        KeycloakProperties keycloakProperties = new KeycloakProperties();
        keycloakProperties.setBaseUrl(BASE_URL);
        keycloakProperties.setRealms(Map.of(AccountType.CUSTOMER, "delivery-customer"));

        KeycloakBackendClientProperties backendClientProperties = new KeycloakBackendClientProperties();
        backendClientProperties.setClientId("delivery-backend");
        backendClientProperties.setClientSecret("test-secret");

        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.build();

        client = new KeycloakAdminClient(
                restClient,
                keycloakProperties,
                new KeycloakServiceAccountTokenProvider(
                        restClient,
                        keycloakProperties,
                        backendClientProperties
                )
        );
    }

    @AfterEach
    void tearDown() {
        server.verify();
    }

    @Test
    void createUser_whenCreated_returnsIdFromLocation() {
        expectToken("token-1");
        server.expect(requestTo(USERS_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-1"))
                .andExpect(content().json("{\"username\":\"customer@example.com\"}"))
                .andRespond(withStatus(HttpStatus.CREATED).location(URI.create(USERS_URL + "/" + USER_ID)));

        assertEquals(
                USER_ID,
                client.createUser(AccountType.CUSTOMER, Map.of("username", "customer@example.com"))
        );
    }

    @Test
    void execute_whenTokenIsStillValid_reusesToken() {
        expectToken("token-1");
        expectLogout("token-1").andRespond(withNoContent());
        expectLogout("token-1").andRespond(withNoContent());

        client.logoutUser(AccountType.CUSTOMER, USER_ID);
        client.logoutUser(AccountType.CUSTOMER, USER_ID);
    }

    @Test
    void execute_whenTokenIsRejected_requestsNewTokenOnce() {
        expectToken("token-1");
        expectLogout("token-1").andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        expectToken("token-2");
        expectLogout("token-2").andRespond(withNoContent());

        client.logoutUser(AccountType.CUSTOMER, USER_ID);
    }

    @Test
    void findByEmail_encodesEmailAndMapsUsers() {
        expectToken("token-1");
        server.expect(requestTo(
                        USERS_URL + "?email=a%2Bb%40example.com&exact=true&briefRepresentation=false"
                ))
                .andRespond(withSuccess("""
                        [{
                          "id": "%s",
                          "username": "a+b@example.com",
                          "enabled": true,
                          "createdTimestamp": 1800000000000,
                          "attributes": {"account_id": ["42"]}
                        }]
                        """.formatted(USER_ID), MediaType.APPLICATION_JSON));

        List<KeycloakUser> users = client.findByEmail(AccountType.CUSTOMER, "a+b@example.com");

        assertAll(
                () -> assertEquals(1, users.size()),
                () -> assertEquals(USER_ID, users.getFirst().id()),
                () -> assertTrue(users.getFirst().enabled()),
                () -> assertTrue(users.getFirst().isLinkedToAccount())
        );
    }

    @Test
    void execute_whenConflict_keepsHttpException() {
        expectToken("token-1");
        server.expect(requestTo(USERS_URL)).andRespond(withStatus(HttpStatus.CONFLICT));

        assertThrows(
                HttpClientErrorException.Conflict.class,
                () -> client.createUser(AccountType.CUSTOMER, Map.of())
        );
    }

    @Test
    void execute_whenKeycloakIsUnreachable_reportsUnavailable() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withException(new IOException("refused")));

        assertTrue(logoutFailure().isUnavailable());
    }

    @Test
    void execute_whenKeycloakReturnsServiceUnavailable_reportsUnavailable() {
        expectToken("token-1");
        expectLogout("token-1").andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertTrue(logoutFailure().isUnavailable());
    }

    @Test
    void execute_whenPermissionIsMissing_reportsRequestFailure() {
        expectToken("token-1");
        expectLogout("token-1").andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertFalse(logoutFailure().isUnavailable());
    }

    @Test
    void execute_whenRequestFails_keepsStatusWithoutResponseBody() {
        expectToken("token-1");
        expectLogout("token-1").andRespond(withStatus(HttpStatus.FORBIDDEN).body("phone 0901234567"));

        IdentityProviderException failure = logoutFailure();

        assertEquals("Keycloak admin request failed status=403", failure.getMessage());
        assertNull(failure.getCause());
    }

    @Test
    void execute_whenTokenRequestIsRejected_keepsStatusWithoutResponseBody() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withStatus(HttpStatus.BAD_REQUEST).body("invalid client"));

        IdentityProviderException failure = logoutFailure();

        assertEquals("Keycloak service account token request failed status=400", failure.getMessage());
        assertNull(failure.getCause());
        assertTrue(failure.isUnavailable());
    }

    private IdentityProviderException logoutFailure() {
        return assertThrows(
                IdentityProviderException.class,
                () -> client.logoutUser(AccountType.CUSTOMER, USER_ID)
        );
    }

    private void expectToken(String token) {
        server.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().formDataContains(Map.of(
                        "grant_type", "client_credentials",
                        "client_id", "delivery-backend",
                        "client_secret", "test-secret"
                )))
                .andRespond(withSuccess(
                        "{\"access_token\":\"%s\",\"expires_in\":300,\"token_type\":\"Bearer\"}".formatted(token),
                        MediaType.APPLICATION_JSON
                ));
    }

    private ResponseActions expectLogout(String token) {
        return server.expect(requestTo(USERS_URL + "/" + USER_ID + "/logout"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }
}
