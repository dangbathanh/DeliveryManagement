package com.project.delivery.shipper.internal.service;

import com.project.delivery.auth.api.exception.IdentityAccountConflictException;
import com.project.delivery.auth.api.exception.IdentityAccountRejectedException;
import com.project.delivery.auth.api.model.CreateIdentityAccountCommand;
import com.project.delivery.auth.api.model.IdentityAccountConflictReason;
import com.project.delivery.auth.api.service.IdentityAccountService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.exception.IdentityProviderException;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.internal.constant.ShipperRegistrationErrorCode;
import com.project.delivery.shipper.internal.model.CreatedShipperAccount;
import com.project.delivery.shipper.internal.model.ShipperPendingRegistration;
import com.project.delivery.shipper.internal.model.ShipperRegistrationData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShipperAccountProvisioningServiceTest {

    private static final long SHIPPER_ID = 42L;
    private static final String EMAIL = "shipper@example.com";
    private static final String PHONE_NUMBER = "0901234567";
    private static final String PASSWORD = "password123";
    private static final String KEYCLOAK_USER_ID = "keycloak-user";
    private static final CreateIdentityAccountCommand COMMAND = new CreateIdentityAccountCommand(
            AccountType.SHIPPER, PHONE_NUMBER, EMAIL, PASSWORD
    );
    private static final CreatedShipperAccount ACCOUNT = new CreatedShipperAccount(
            SHIPPER_ID, ShipperAccessStatus.ACTIVE
    );

    @Mock
    private ShipperRegistrationAccountTransactionalService accountTransactionalService;

    @Mock
    private IdentityAccountService identityAccountService;

    @Mock
    private ShipperIdentitySyncService identitySyncService;

    @InjectMocks
    private ShipperAccountProvisioningService service;

    @Test
    void provision_createsKeycloakUserThenAccountThenActivatesLogin() {
        ShipperPendingRegistration pending = pending();
        when(identityAccountService.createDisabledAccount(COMMAND)).thenReturn(KEYCLOAK_USER_ID);
        when(accountTransactionalService.createAccount(pending, KEYCLOAK_USER_ID)).thenReturn(ACCOUNT);

        assertSame(ACCOUNT, service.provision(pending, PASSWORD));

        InOrder order = inOrder(accountTransactionalService, identityAccountService, identitySyncService);
        order.verify(accountTransactionalService).rejectIfShipperExists(EMAIL, PHONE_NUMBER);
        order.verify(identityAccountService).createDisabledAccount(COMMAND);
        order.verify(accountTransactionalService).createAccount(pending, KEYCLOAK_USER_ID);
        order.verify(identitySyncService).synchronize(SHIPPER_ID);
    }

    @Test
    void provision_whenAccountExists_doesNotCallKeycloak() {
        BusinessException failure = new BusinessException(ShipperRegistrationErrorCode.SHIPPER_EMAIL_EXISTS);
        doThrow(failure).when(accountTransactionalService)
                .rejectIfShipperExists(EMAIL, PHONE_NUMBER);
        ShipperPendingRegistration pending = pending();

        assertSame(failure, assertThrows(
                BusinessException.class,
                () -> service.provision(pending, PASSWORD)
        ));
        verifyNoInteractions(identityAccountService, identitySyncService);
    }

    @Test
    void provision_whenKeycloakIsUnavailable_doesNotCreateAccount() {
        IdentityProviderException failure = new IdentityProviderException("down", null, true);
        when(identityAccountService.createDisabledAccount(COMMAND)).thenThrow(failure);
        ShipperPendingRegistration pending = pending();

        assertSame(failure, assertThrows(
                IdentityProviderException.class,
                () -> service.provision(pending, PASSWORD)
        ));
        verify(accountTransactionalService, never()).createAccount(any(), any());
    }

    @Test
    void provision_whenAccountCreationFails_deletesKeycloakUser() {
        ShipperPendingRegistration pending = pending();
        RuntimeException failure = new RuntimeException("database");
        when(identityAccountService.createDisabledAccount(COMMAND)).thenReturn(KEYCLOAK_USER_ID);
        when(accountTransactionalService.createAccount(pending, KEYCLOAK_USER_ID)).thenThrow(failure);

        assertSame(failure, assertThrows(
                RuntimeException.class,
                () -> service.provision(pending, PASSWORD)
        ));
        verify(identityAccountService).deleteAccount(AccountType.SHIPPER, KEYCLOAK_USER_ID);
        verifyNoInteractions(identitySyncService);
    }

    @Test
    void provision_whenAccountWasCommittedDespiteFailure_keepsKeycloakUser() {
        ShipperPendingRegistration pending = pending();
        when(identityAccountService.createDisabledAccount(COMMAND)).thenReturn(KEYCLOAK_USER_ID);
        when(accountTransactionalService.createAccount(pending, KEYCLOAK_USER_ID))
                .thenThrow(new RuntimeException("connection lost"));
        when(accountTransactionalService.existsByKeycloakUserId(KEYCLOAK_USER_ID)).thenReturn(true);

        assertThrows(RuntimeException.class, () -> service.provision(pending, PASSWORD));

        verify(identityAccountService, never()).deleteAccount(any(), any());
    }

    @Test
    void provision_whenCleanupFails_keepsOriginalFailure() {
        ShipperPendingRegistration pending = pending();
        RuntimeException failure = new RuntimeException("database");
        RuntimeException cleanupFailure = new IdentityProviderException("down", null, true);
        when(identityAccountService.createDisabledAccount(COMMAND)).thenReturn(KEYCLOAK_USER_ID);
        when(accountTransactionalService.createAccount(pending, KEYCLOAK_USER_ID)).thenThrow(failure);
        doThrow(cleanupFailure).when(identityAccountService)
                .deleteAccount(AccountType.SHIPPER, KEYCLOAK_USER_ID);

        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.provision(pending, PASSWORD)
        );

        assertAll(
                () -> assertSame(failure, thrown),
                () -> assertSame(cleanupFailure, thrown.getSuppressed()[0])
        );
    }

    @Test
    void provision_whenActivationFails_stillReturnsAccount() {
        ShipperPendingRegistration pending = pending();
        when(identityAccountService.createDisabledAccount(COMMAND)).thenReturn(KEYCLOAK_USER_ID);
        when(accountTransactionalService.createAccount(pending, KEYCLOAK_USER_ID)).thenReturn(ACCOUNT);
        doThrow(new IdentityProviderException("down", null, true))
                .when(identitySyncService).synchronize(SHIPPER_ID);

        assertSame(ACCOUNT, service.provision(pending, PASSWORD));
    }

    @ParameterizedTest
    @CsvSource({
            "USERNAME_EXISTS, error.shipper.phone.exists",
            "EMAIL_EXISTS, error.shipper.email.exists",
            "REGISTRATION_IN_PROGRESS, error.register.verification.in.progress"
    })
    void provision_whenKeycloakUserConflicts_mapsErrorCode(
            IdentityAccountConflictReason reason,
            String expectedCode
    ) {
        when(identityAccountService.createDisabledAccount(COMMAND))
                .thenThrow(new IdentityAccountConflictException(reason));

        assertErrorCode(expectedCode);
    }

    @Test
    void provision_whenKeycloakRejectsData_returnsBusinessError() {
        when(identityAccountService.createDisabledAccount(COMMAND))
                .thenThrow(new IdentityAccountRejectedException(null));

        assertErrorCode(ShipperRegistrationErrorCode.ACCOUNT_DATA_REJECTED);
    }

    private void assertErrorCode(String expectedCode) {
        ShipperPendingRegistration pending = pending();
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.provision(pending, PASSWORD)
        );
        assertEquals(expectedCode, exception.getCode());
    }

    private ShipperPendingRegistration pending() {
        return ShipperPendingRegistration.start(
                AccountType.SHIPPER,
                EMAIL,
                new ShipperRegistrationData(PHONE_NUMBER),
                "encoded-otp",
                Instant.parse("2030-01-01T00:00:00Z")
        );
    }
}
