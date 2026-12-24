package com.project.delivery.customer.internal.service;

import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.model.CustomerIdentitySyncState;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerIdentitySyncTransactionalServiceTest {

    private static final long CUSTOMER_ID = 42L;
    private static final String KEYCLOAK_USER_ID = "keycloak-user";

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerIdentitySyncTransactionalService service;

    @Test
    void findPending_whenAccountIsPending_returnsCurrentAccess() {
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer()));

        assertEquals(Optional.of(state(true)), service.findPending(CUSTOMER_ID));
    }

    @Test
    void findPending_whenAccountIsSynchronized_returnsEmpty() {
        Customer customer = customer();
        customer.completeKeycloakSync(true);
        when(customerRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer));

        assertTrue(service.findPending(CUSTOMER_ID).isEmpty());
    }

    @Test
    void complete_whenAccessIsUnchanged_clearsPending() {
        Customer customer = customer();
        when(customerRepository.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(customer));

        service.complete(state(true));

        assertFalse(customer.isKeycloakSyncPending());
    }

    @Test
    void complete_whenAccessChangedMeanwhile_marksPendingAgain() {
        Customer customer = customer();
        Instant now = Instant.parse("2030-01-01T00:00:00Z");
        customer.suspend(now.plusSeconds(60), "reason", 1L, now);
        customer.completeKeycloakSync(false);
        when(customerRepository.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(customer));

        service.complete(state(true));

        assertTrue(customer.isKeycloakSyncPending());
    }

    private Customer customer() {
        Customer customer = Customer.builder().keycloakUserId(KEYCLOAK_USER_ID).build();
        customer.setId(CUSTOMER_ID);
        return customer;
    }

    private CustomerIdentitySyncState state(boolean loginAllowed) {
        return new CustomerIdentitySyncState(CUSTOMER_ID, KEYCLOAK_USER_ID, loginAllowed);
    }
}
