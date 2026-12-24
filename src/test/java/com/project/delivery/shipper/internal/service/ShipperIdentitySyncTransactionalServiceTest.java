package com.project.delivery.shipper.internal.service;

import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.model.ShipperIdentitySyncState;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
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
class ShipperIdentitySyncTransactionalServiceTest {

    private static final long SHIPPER_ID = 42L;
    private static final String KEYCLOAK_USER_ID = "keycloak-user";

    @Mock
    private ShipperRepository shipperRepository;

    @InjectMocks
    private ShipperIdentitySyncTransactionalService service;

    @Test
    void findPending_whenAccountIsPending_returnsCurrentAccess() {
        when(shipperRepository.findById(SHIPPER_ID)).thenReturn(Optional.of(shipper()));

        assertEquals(Optional.of(state(true)), service.findPending(SHIPPER_ID));
    }

    @Test
    void findPending_whenAccountIsSynchronized_returnsEmpty() {
        Shipper shipper = shipper();
        shipper.completeKeycloakSync(true);
        when(shipperRepository.findById(SHIPPER_ID)).thenReturn(Optional.of(shipper));

        assertTrue(service.findPending(SHIPPER_ID).isEmpty());
    }

    @Test
    void complete_whenAccessIsUnchanged_clearsPending() {
        Shipper shipper = shipper();
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID)).thenReturn(Optional.of(shipper));

        service.complete(state(true));

        assertFalse(shipper.isKeycloakSyncPending());
    }

    @Test
    void complete_whenAccessChangedMeanwhile_marksPendingAgain() {
        Shipper shipper = shipper();
        Instant now = Instant.parse("2030-01-01T00:00:00Z");
        shipper.suspend(now.plusSeconds(60), "reason", 1L, now);
        shipper.completeKeycloakSync(false);
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID)).thenReturn(Optional.of(shipper));

        service.complete(state(true));

        assertTrue(shipper.isKeycloakSyncPending());
    }

    private Shipper shipper() {
        Shipper shipper = Shipper.builder()
                .onboardingStatus(ShipperOnboardingStatus.APPROVED)
                .keycloakUserId(KEYCLOAK_USER_ID).build();
        shipper.setId(SHIPPER_ID);
        return shipper;
    }

    private ShipperIdentitySyncState state(boolean loginAllowed) {
        return new ShipperIdentitySyncState(SHIPPER_ID, KEYCLOAK_USER_ID, loginAllowed);
    }
}
