package com.project.delivery.auth.internal.service;

import com.project.delivery.auth.api.exception.IdentityAccountConflictException;
import com.project.delivery.auth.api.exception.IdentityAccountNotFoundException;
import com.project.delivery.auth.api.exception.IdentityAccountRejectedException;
import com.project.delivery.auth.api.model.CreateIdentityAccountCommand;
import com.project.delivery.auth.api.model.IdentityAccountConflictReason;
import com.project.delivery.auth.internal.client.KeycloakAdminClient;
import com.project.delivery.auth.internal.client.KeycloakUser;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.IdentityProviderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KeycloakIdentityAccountServiceTest {

    private static final String PHONE = "0901234567";
    private static final String EMAIL = "shipper@example.com";
    private static final String USER_ID = "new-user";
    private static final CreateIdentityAccountCommand COMMAND = new CreateIdentityAccountCommand(
            AccountType.SHIPPER, PHONE, EMAIL, "password123"
    );

    @Mock
    private KeycloakAdminClient keycloakAdminClient;

    @Captor
    private ArgumentCaptor<Map<String, Object>> representationCaptor;

    @InjectMocks
    private KeycloakIdentityAccountService service;

    @Test
    void createDisabledAccount_createsVerifiedUserWithoutAccountId() {
        when(keycloakAdminClient.createUser(eq(AccountType.SHIPPER), anyMap())).thenReturn(USER_ID);

        assertEquals(USER_ID, service.createDisabledAccount(COMMAND));

        verify(keycloakAdminClient).createUser(eq(AccountType.SHIPPER), representationCaptor.capture());
        Map<String, Object> representation = representationCaptor.getValue();
        assertAll(
                () -> assertEquals(PHONE, representation.get("username")),
                () -> assertEquals(EMAIL, representation.get("email")),
                () -> assertEquals(true, representation.get("emailVerified")),
                () -> assertEquals(false, representation.get("enabled")),
                () -> assertFalse(representation.containsKey("attributes"))
        );
    }

    @Test
    void createDisabledAccount_whenAbandonedUserExists_replacesUser() {
        when(keycloakAdminClient.createUser(eq(AccountType.SHIPPER), anyMap()))
                .thenThrow(clientError(HttpStatus.CONFLICT))
                .thenReturn(USER_ID);
        KeycloakUser abandoned = user(false, 600, Map.of());
        when(keycloakAdminClient.findByUsername(AccountType.SHIPPER, PHONE)).thenReturn(List.of(abandoned));
        when(keycloakAdminClient.findByEmail(AccountType.SHIPPER, EMAIL)).thenReturn(List.of(abandoned));

        assertEquals(USER_ID, service.createDisabledAccount(COMMAND));

        verify(keycloakAdminClient, times(1)).deleteUser(AccountType.SHIPPER, "old-user");
    }

    @Test
    void createDisabledAccount_whenExistingUserIsEnabled_reportsUsernameConflict() {
        assertConflict(
                user(true, 600, Map.of()),
                IdentityAccountConflictReason.USERNAME_EXISTS
        );
    }

    @Test
    void createDisabledAccount_whenExistingUserIsRestricted_neverDeletesUser() {
        assertConflict(
                user(false, 600, Map.of("account_id", List.of("7"))),
                IdentityAccountConflictReason.USERNAME_EXISTS
        );
    }

    @Test
    void createDisabledAccount_whenExistingUserIsRecent_reportsRegistrationInProgress() {
        assertConflict(
                user(false, 10, Map.of()),
                IdentityAccountConflictReason.REGISTRATION_IN_PROGRESS
        );
    }

    @Test
    void createDisabledAccount_whenOnlyEmailIsTaken_reportsEmailConflict() {
        when(keycloakAdminClient.createUser(eq(AccountType.SHIPPER), anyMap()))
                .thenThrow(clientError(HttpStatus.CONFLICT));
        when(keycloakAdminClient.findByUsername(AccountType.SHIPPER, PHONE)).thenReturn(List.of());
        when(keycloakAdminClient.findByEmail(AccountType.SHIPPER, EMAIL))
                .thenReturn(List.of(user(true, 600, Map.of())));

        IdentityAccountConflictException exception = assertThrows(
                IdentityAccountConflictException.class,
                () -> service.createDisabledAccount(COMMAND)
        );

        assertEquals(IdentityAccountConflictReason.EMAIL_EXISTS, exception.getReason());
    }

    @Test
    void createDisabledAccount_whenDataIsRejected_throwsRejected() {
        when(keycloakAdminClient.createUser(eq(AccountType.SHIPPER), anyMap()))
                .thenThrow(clientError(HttpStatus.BAD_REQUEST));

        assertThrows(
                IdentityAccountRejectedException.class,
                () -> service.createDisabledAccount(COMMAND)
        );
    }

    @Test
    void synchronizeAccess_whenLoginIsAllowed_enablesUserAndKeepsAttributes() {
        when(keycloakAdminClient.getRepresentation(AccountType.SHIPPER, USER_ID)).thenReturn(Map.of(
                "username", PHONE,
                "enabled", false,
                "attributes", Map.of("locale", List.of("vi"))
        ));

        service.synchronizeAccess(AccountType.SHIPPER, USER_ID, 42L, true);

        verify(keycloakAdminClient).updateUser(
                AccountType.SHIPPER,
                USER_ID,
                Map.of(
                        "username", PHONE,
                        "enabled", true,
                        "attributes", Map.of("locale", List.of("vi"), "account_id", List.of("42"))
                )
        );
        verify(keycloakAdminClient, never()).logoutUser(any(), any());
    }

    @Test
    void synchronizeAccess_whenLoginIsNotAllowed_disablesAndLogsOutUser() {
        when(keycloakAdminClient.getRepresentation(AccountType.SHIPPER, USER_ID))
                .thenReturn(Map.of("username", PHONE, "enabled", true));

        service.synchronizeAccess(AccountType.SHIPPER, USER_ID, 42L, false);

        verify(keycloakAdminClient).updateUser(
                eq(AccountType.SHIPPER), eq(USER_ID), representationCaptor.capture()
        );
        assertEquals(false, representationCaptor.getValue().get("enabled"));
        verify(keycloakAdminClient).logoutUser(AccountType.SHIPPER, USER_ID);
    }

    @Test
    void synchronizeAccess_whenUserIsMissing_throwsNotFound() {
        when(keycloakAdminClient.getRepresentation(AccountType.SHIPPER, USER_ID))
                .thenThrow(clientError(HttpStatus.NOT_FOUND));

        assertThrows(
                IdentityAccountNotFoundException.class,
                () -> service.synchronizeAccess(AccountType.SHIPPER, USER_ID, 42L, true)
        );
    }

    @Test
    void deleteAccount_whenUserIsMissing_completes() {
        doThrow(clientError(HttpStatus.NOT_FOUND))
                .when(keycloakAdminClient).deleteUser(AccountType.SHIPPER, USER_ID);

        assertDoesNotThrow(() -> service.deleteAccount(AccountType.SHIPPER, USER_ID));
    }

    @Test
    void deleteAccount_whenKeycloakRejects_keepsStatusWithoutResponseBody() {
        doThrow(clientError(HttpStatus.BAD_REQUEST))
                .when(keycloakAdminClient).deleteUser(AccountType.SHIPPER, USER_ID);

        IdentityProviderException exception = assertThrows(
                IdentityProviderException.class,
                () -> service.deleteAccount(AccountType.SHIPPER, USER_ID)
        );

        assertEquals("Keycloak rejected an account operation status=400", exception.getMessage());
        assertNull(exception.getCause());
        assertFalse(exception.isUnavailable());
    }

    private void assertConflict(KeycloakUser existing, IdentityAccountConflictReason expectedReason) {
        when(keycloakAdminClient.createUser(eq(AccountType.SHIPPER), anyMap()))
                .thenThrow(clientError(HttpStatus.CONFLICT));
        when(keycloakAdminClient.findByUsername(AccountType.SHIPPER, PHONE)).thenReturn(List.of(existing));

        IdentityAccountConflictException exception = assertThrows(
                IdentityAccountConflictException.class,
                () -> service.createDisabledAccount(COMMAND)
        );

        assertEquals(expectedReason, exception.getReason());
        verify(keycloakAdminClient, never()).deleteUser(any(), any());
    }

    private KeycloakUser user(boolean enabled, long ageSeconds, Map<String, List<String>> attributes) {
        return new KeycloakUser(
                "old-user",
                enabled,
                Instant.now().minusSeconds(ageSeconds).toEpochMilli(),
                attributes
        );
    }

    private HttpClientErrorException clientError(HttpStatus status) {
        return HttpClientErrorException.create(
                status,
                status.getReasonPhrase(),
                HttpHeaders.EMPTY,
                new byte[0],
                StandardCharsets.UTF_8
        );
    }
}
