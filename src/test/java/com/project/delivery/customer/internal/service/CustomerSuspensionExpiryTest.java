package com.project.delivery.customer.internal.service;

import com.project.delivery.core.config.AccountAccessProperties;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.event.CustomerAccessChangedEvent;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerSuspensionExpiryTest {

    private static final long CUSTOMER_ID = 42L;
    private static final Instant NOW = Instant.parse("2030-01-01T00:00:00Z");

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private CustomerSuspensionExpiryTransactionalService expiryTransactionalService;

    @Test
    void restoreIfExpired_whenSuspensionExpired_restoresAndPublishesChange() {
        Customer customer = suspendedUntil(NOW.minusSeconds(1));
        customer.completeKeycloakSync(false);

        assertTrue(transactionalService().restoreIfExpired(CUSTOMER_ID, NOW));

        assertAll(
                () -> assertTrue(customer.isLoginAllowed()),
                () -> assertTrue(customer.isKeycloakSyncPending())
        );
        verify(eventPublisher).publishEvent(new CustomerAccessChangedEvent(CUSTOMER_ID));
    }

    @Test
    void restoreIfExpired_whenSuspensionIsActive_changesNothing() {
        Customer customer = suspendedUntil(NOW.plusSeconds(1));

        assertFalse(transactionalService().restoreIfExpired(CUSTOMER_ID, NOW));

        assertFalse(customer.isLoginAllowed());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void restoreExpired_whenOneRestoreFails_continues() {
        AccountAccessProperties properties = new AccountAccessProperties();
        properties.getSuspensionExpiry().setBatchSize(10);
        when(customerRepository.findExpiredSuspensionIds(
                any(Instant.class), eq(0L), eq(PageRequest.ofSize(10))
        )).thenReturn(List.of(1L, 2L));
        when(expiryTransactionalService.restoreIfExpired(eq(1L), any(Instant.class)))
                .thenThrow(new IllegalStateException("lock timeout"));

        new CustomerSuspensionExpiryBatchService(
                customerRepository,
                expiryTransactionalService,
                properties
        ).restoreExpired();

        verify(expiryTransactionalService).restoreIfExpired(eq(2L), any(Instant.class));
    }

    private CustomerSuspensionExpiryTransactionalService transactionalService() {
        return new CustomerSuspensionExpiryTransactionalService(customerRepository, eventPublisher);
    }

    private Customer suspendedUntil(Instant until) {
        Customer customer = Customer.builder().build();
        customer.suspend(until, "reason", 1L, NOW.minusSeconds(3600));
        when(customerRepository.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(customer));
        return customer;
    }
}
