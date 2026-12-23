package com.project.delivery.customer.internal.service;

import com.project.delivery.auth.api.exception.IdentityAccountConflictException;
import com.project.delivery.auth.api.exception.IdentityAccountRejectedException;
import com.project.delivery.auth.api.model.CreateIdentityAccountCommand;
import com.project.delivery.auth.api.service.IdentityAccountService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.internal.constant.CustomerRegistrationErrorCode;
import com.project.delivery.customer.internal.model.CreatedCustomerAccount;
import com.project.delivery.customer.internal.model.CustomerPendingRegistration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerAccountProvisioningService {

    private final CustomerRegistrationAccountTransactionalService accountTransactionalService;
    private final IdentityAccountService identityAccountService;
    private final CustomerIdentitySyncService identitySyncService;

    public CreatedCustomerAccount provision(
            CustomerPendingRegistration pending,
            String password
    ) {
        accountTransactionalService.rejectIfCustomerExists(
                pending.normalizedEmail(),
                pending.registrationData().phoneNumber(),
                pending.registrationData().username()
        );

        String keycloakUserId = createIdentityAccount(pending, password);
        CreatedCustomerAccount account = createAccount(pending, keycloakUserId);
        activateLogin(account.customerId());
        return account;
    }

    private String createIdentityAccount(
            CustomerPendingRegistration pending,
            String password
    ) {
        try {
            return identityAccountService.createDisabledAccount(
                    new CreateIdentityAccountCommand(
                            AccountType.CUSTOMER,
                            pending.normalizedEmail(),
                            pending.normalizedEmail(),
                            password
                    )
            );
        } catch (IdentityAccountConflictException exception) {
            throw conflict(exception);
        } catch (IdentityAccountRejectedException exception) {
            throw new BusinessException(
                    CustomerRegistrationErrorCode.ACCOUNT_DATA_REJECTED
            );
        }
    }

    private CreatedCustomerAccount createAccount(
            CustomerPendingRegistration pending,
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
                identityAccountService.deleteAccount(AccountType.CUSTOMER, keycloakUserId);
            }
        } catch (RuntimeException cleanupFailure) {
            accountCreationFailure.addSuppressed(cleanupFailure);
            log.warn(
                    "Keycloak user of a failed Customer registration was not removed. keycloakUserId={}",
                    keycloakUserId
            );
        }
    }

    private void activateLogin(Long customerId) {
        try {
            identitySyncService.synchronize(customerId);
        } catch (RuntimeException exception) {
            log.warn(
                    "Customer login activation is deferred to the retry job. customerId={}",
                    customerId,
                    exception
            );
        }
    }

    private BusinessException conflict(IdentityAccountConflictException exception) {
        return switch (exception.getReason()) {
            case USERNAME_EXISTS, EMAIL_EXISTS -> new BusinessException(
                    CustomerRegistrationErrorCode.EMAIL_EXISTS
            );
            case REGISTRATION_IN_PROGRESS -> new BusinessException(
                    HttpStatus.CONFLICT,
                    CustomerRegistrationErrorCode.VERIFICATION_IN_PROGRESS
            );
        };
    }
}
