package com.project.delivery.customer.internal.service;

import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerLoginAccountStateServiceTest {

    private static final Long CUSTOMER_ID = 42L;

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerLoginAccountStateService service;

    @Test
    void loadEligibleAccount_whenAccountIsMissing_returnsBadCredentials() {
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.empty());

        BusinessException failure = assertThrows(
                BusinessException.class, () -> service.loadEligibleAccount(CUSTOMER_ID)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, failure.getHttpStatus());
        assertEquals(ErrorCode.BAD_CREDENTIALS, failure.getCode());
    }

    @Test
    void loadEligibleAccount_whenAccountIsBanned_rejectsLogin() {
        stubAccount(Customer.builder().accountStatus(AccountStatus.BANNED).build());

        assertLoginForbidden(ErrorCode.ACCOUNT_BANNED);
    }

    @Test
    void loadEligibleAccount_whenAccountIsInactive_rejectsLogin() {
        stubAccount(Customer.builder().accountStatus(AccountStatus.INACTIVE).build());

        assertLoginForbidden(ErrorCode.ACCOUNT_INACTIVE);
    }

    @Test
    void loadEligibleAccount_whenSuspensionIsStillInEffect_rejectsLogin() {
        Customer customer = Customer.builder()
                .accountStatus(AccountStatus.SUSPENDED)
                .suspendedUntil(Instant.now().plusSeconds(3600))
                .build();
        stubAccount(customer);

        assertLoginForbidden(ErrorCode.ACCOUNT_SUSPENDED);
    }

    @Test
    void loadEligibleAccount_whenSuspensionHasExpired_restoresAccountAndAllowsLogin() {
        Customer customer = Customer.builder()
                .accountStatus(AccountStatus.SUSPENDED)
                .suspendedUntil(Instant.now().minusSeconds(3600))
                .build();
        stubAccount(customer);

        AccountTokenData account = service.loadEligibleAccount(CUSTOMER_ID);

        assertEquals(AccountStatus.ACTIVE, customer.getAccountStatus());
        assertNull(customer.getSuspendedUntil());
        assertEquals(new AccountTokenData(CUSTOMER_ID, Set.of()), account);
    }

    private void stubAccount(Customer customer) {
        customer.setId(CUSTOMER_ID);
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer));
    }

    private void assertLoginForbidden(String expectedErrorCode) {
        BusinessException failure = assertThrows(
                BusinessException.class, () -> service.loadEligibleAccount(CUSTOMER_ID)
        );

        assertEquals(HttpStatus.FORBIDDEN, failure.getHttpStatus());
        assertEquals(expectedErrorCode, failure.getCode());
    }
}
