package com.project.delivery.customer.internal.service;

import com.project.delivery.core.config.AccountAccessProperties;
import com.project.delivery.core.exception.IdentityProviderException;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerIdentitySyncBatchServiceTest {

    private static final PageRequest PAGE = PageRequest.ofSize(2);

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerIdentitySyncService identitySyncService;

    private CustomerIdentitySyncBatchService service;

    @BeforeEach
    void setUp() {
        AccountAccessProperties properties = new AccountAccessProperties();
        properties.getIdentitySync().setBatchSize(2);
        service = new CustomerIdentitySyncBatchService(customerRepository, identitySyncService, properties);
        when(customerRepository.findKeycloakSyncPendingIds(0L, PAGE)).thenReturn(List.of(1L, 2L));
    }

    @Test
    void synchronizePending_whenOneAccountFails_continuesWithNextPage() {
        when(customerRepository.findKeycloakSyncPendingIds(2L, PAGE)).thenReturn(List.of(3L));
        doThrow(new IdentityProviderException("rejected", null, false))
                .when(identitySyncService).synchronize(1L);
        doThrow(new IllegalStateException("unexpected"))
                .when(identitySyncService).synchronize(2L);

        service.synchronizePending();

        verify(identitySyncService).synchronize(3L);
    }

    @Test
    void synchronizePending_whenKeycloakIsUnavailable_stopsBatch() {
        doThrow(new IdentityProviderException("down", null, true))
                .when(identitySyncService).synchronize(1L);

        service.synchronizePending();

        verify(identitySyncService, never()).synchronize(2L);
        verify(customerRepository, never()).findKeycloakSyncPendingIds(2L, PAGE);
    }
}
