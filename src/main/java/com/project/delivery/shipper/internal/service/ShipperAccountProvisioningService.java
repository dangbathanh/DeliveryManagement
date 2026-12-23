package com.project.delivery.shipper.internal.service;

import com.project.delivery.auth.api.exception.IdentityAccountConflictException;
import com.project.delivery.auth.api.exception.IdentityAccountRejectedException;
import com.project.delivery.auth.api.model.CreateIdentityAccountCommand;
import com.project.delivery.auth.api.service.IdentityAccountService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.internal.constant.ShipperRegistrationErrorCode;
import com.project.delivery.shipper.internal.model.CreatedShipperAccount;
import com.project.delivery.shipper.internal.model.ShipperPendingRegistration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperAccountProvisioningService {

    private final ShipperRegistrationAccountTransactionalService accountTransactionalService;
    private final IdentityAccountService identityAccountService;
    private final ShipperIdentitySyncService identitySyncService;

    public CreatedShipperAccount provision(
            ShipperPendingRegistration pending,
            String password
    ) {
        accountTransactionalService.rejectIfShipperExists(
                pending.normalizedEmail(),
                pending.registrationData().phoneNumber()
        );

        String keycloakUserId = createIdentityAccount(pending, password);
        CreatedShipperAccount account = createAccount(pending, keycloakUserId);
        activateLogin(account.shipperId());
        return account;
    }

    private String createIdentityAccount(
            ShipperPendingRegistration pending,
            String password
    ) {
        try {
            return identityAccountService.createDisabledAccount(
                    new CreateIdentityAccountCommand(
                            AccountType.SHIPPER,
                            pending.registrationData().phoneNumber(),
                            pending.normalizedEmail(),
                            password
                    )
            );
        } catch (IdentityAccountConflictException exception) {
            throw conflict(exception);
        } catch (IdentityAccountRejectedException exception) {
            throw new BusinessException(
                    ShipperRegistrationErrorCode.ACCOUNT_DATA_REJECTED
            );
        }
    }

    private CreatedShipperAccount createAccount(
            ShipperPendingRegistration pending,
            String keycloakUserId
    ) {
        try {
            return accountTransactionalService.createAccount(pending, keycloakUserId);
        } catch (RuntimeException accountCreationFailure) {
            removeUnlinkedIdentityAccount(keycloakUserId, accountCreationFailure);
            throw accountCreationFailure;
        }
    }

    private void removeUnlinkedIdentityAccount(
            String keycloakUserId,
            RuntimeException accountCreationFailure
    ) {
        try {
            if (!accountTransactionalService.existsByKeycloakUserId(keycloakUserId)) {
                identityAccountService.deleteAccount(AccountType.SHIPPER, keycloakUserId);
            }
        } catch (RuntimeException cleanupFailure) {
            accountCreationFailure.addSuppressed(cleanupFailure);
            log.warn(
                    "Keycloak user of a failed Shipper registration was not removed. keycloakUserId={}",
                    keycloakUserId
            );
        }
    }

    private void activateLogin(Long shipperId) {
        try {
            identitySyncService.synchronize(shipperId);
        } catch (RuntimeException exception) {
            log.warn(
                    "Shipper login activation is deferred to the retry job. shipperId={}",
                    shipperId,
                    exception
            );
        }
    }

    private BusinessException conflict(IdentityAccountConflictException exception) {
        return switch (exception.getReason()) {
            case USERNAME_EXISTS -> new BusinessException(
                    ShipperRegistrationErrorCode.SHIPPER_PHONE_EXISTS
            );
            case EMAIL_EXISTS -> new BusinessException(
                    ShipperRegistrationErrorCode.SHIPPER_EMAIL_EXISTS
            );
            case REGISTRATION_IN_PROGRESS -> new BusinessException(
                    HttpStatus.CONFLICT,
                    ShipperRegistrationErrorCode.VERIFICATION_IN_PROGRESS
            );
        };
    }
}
