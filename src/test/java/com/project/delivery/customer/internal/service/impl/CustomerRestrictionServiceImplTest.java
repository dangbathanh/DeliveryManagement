package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.customer.api.model.BanCustomerCommand;
import com.project.delivery.customer.api.model.RestoreCustomerCommand;
import com.project.delivery.customer.api.model.SuspendCustomerCommand;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.event.CustomerAccessChangedEvent;
import com.project.delivery.customer.internal.mapper.CustomerRestrictionMapper;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.RedisConnectionFailureException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerRestrictionServiceImplTest {

    private static final long CUSTOMER_ID = 42L;
    private static final long ADMIN_ID = 1L;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerRestrictionMapper customerRestrictionMapper;

    @Mock
    private AccessTokenRevocationService accessTokenRevocationService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private CustomerRestrictionServiceImpl service;

    private Customer customer;

    @BeforeEach
    void setUp() {
        customer = Customer.builder().build();
        customer.setId(CUSTOMER_ID);
        customer.completeKeycloakSync(true);
        when(customerRepository.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(customer));
    }

    @Test
    void suspend_revokesTokensAndRequestsSync() {
        service.suspend(suspendCommand());

        verifyRestrictionRequested();
    }

    @Test
    void ban_revokesTokensAndRequestsSync() {
        service.ban(new BanCustomerCommand(CUSTOMER_ID, ADMIN_ID, "reason"));

        verifyRestrictionRequested();
    }

    @Test
    void restore_requestsSyncWithoutRevokingTokens() {
        customer.ban("reason", ADMIN_ID, Instant.now());
        customer.completeKeycloakSync(false);

        service.restore(new RestoreCustomerCommand(CUSTOMER_ID, ADMIN_ID));

        assertAll(
                () -> assertTrue(customer.isLoginAllowed()),
                () -> assertTrue(customer.isKeycloakSyncPending())
        );
        verify(eventPublisher).publishEvent(new CustomerAccessChangedEvent(CUSTOMER_ID));
        verifyNoInteractions(accessTokenRevocationService);
    }

    @Test
    void suspend_whenRedisIsUnavailable_failsWithoutRequestingSync() {
        doThrow(new RedisConnectionFailureException("Redis is down"))
                .when(accessTokenRevocationService)
                .revokeIssuedBefore(eq(AccountType.CUSTOMER), eq(CUSTOMER_ID), any(Instant.class));
        SuspendCustomerCommand command = suspendCommand();

        assertThrows(RedisConnectionFailureException.class, () -> service.suspend(command));

        verifyNoInteractions(eventPublisher);
    }

    private SuspendCustomerCommand suspendCommand() {
        return new SuspendCustomerCommand(
                CUSTOMER_ID,
                ADMIN_ID,
                "reason",
                Instant.now().plusSeconds(3600)
        );
    }

    private void verifyRestrictionRequested() {
        assertAll(
                () -> assertFalse(customer.isLoginAllowed()),
                () -> assertTrue(customer.isKeycloakSyncPending())
        );
        verify(accessTokenRevocationService).revokeIssuedBefore(
                eq(AccountType.CUSTOMER), eq(CUSTOMER_ID), any(Instant.class)
        );
        verify(eventPublisher).publishEvent(new CustomerAccessChangedEvent(CUSTOMER_ID));
    }
}
