package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.config.AccountAccessProperties;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.event.ShipperAccessChangedEvent;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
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
class ShipperSuspensionExpiryTest {

    private static final long SHIPPER_ID = 42L;
    private static final Instant NOW = Instant.parse("2030-01-01T00:00:00Z");

    @Mock
    private ShipperRepository shipperRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private ShipperSuspensionExpiryTransactionalService expiryTransactionalService;

    @Test
    void restoreIfExpired_whenSuspensionExpired_restoresAndPublishesChange() {
        Shipper shipper = suspendedUntil(NOW.minusSeconds(1));
        shipper.completeKeycloakSync(false);

        assertTrue(transactionalService().restoreIfExpired(SHIPPER_ID, NOW));

        assertAll(
                () -> assertTrue(shipper.isLoginAllowed()),
                () -> assertTrue(shipper.isKeycloakSyncPending())
        );
        verify(eventPublisher).publishEvent(new ShipperAccessChangedEvent(SHIPPER_ID));
    }

    @Test
    void restoreIfExpired_whenSuspensionIsActive_changesNothing() {
        Shipper shipper = suspendedUntil(NOW.plusSeconds(1));

        assertFalse(transactionalService().restoreIfExpired(SHIPPER_ID, NOW));

        assertFalse(shipper.isLoginAllowed());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void restoreExpired_whenOneRestoreFails_continues() {
        AccountAccessProperties properties = new AccountAccessProperties();
        properties.getSuspensionExpiry().setBatchSize(10);
        when(shipperRepository.findExpiredSuspensionIds(
                any(Instant.class), eq(0L), eq(PageRequest.ofSize(10))
        )).thenReturn(List.of(1L, 2L));
        when(expiryTransactionalService.restoreIfExpired(eq(1L), any(Instant.class)))
                .thenThrow(new IllegalStateException("lock timeout"));

        new ShipperSuspensionExpiryBatchService(
                shipperRepository,
                expiryTransactionalService,
                properties
        ).restoreExpired();

        verify(expiryTransactionalService).restoreIfExpired(eq(2L), any(Instant.class));
    }

    private ShipperSuspensionExpiryTransactionalService transactionalService() {
        return new ShipperSuspensionExpiryTransactionalService(shipperRepository, eventPublisher);
    }

    private Shipper suspendedUntil(Instant until) {
        Shipper shipper = Shipper.builder()
                .onboardingStatus(ShipperOnboardingStatus.APPROVED)
                .build();
        shipper.suspend(until, "reason", 1L, NOW.minusSeconds(3600));
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID)).thenReturn(Optional.of(shipper));
        return shipper;
    }
}
