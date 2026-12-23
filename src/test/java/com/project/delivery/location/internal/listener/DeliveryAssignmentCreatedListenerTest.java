package com.project.delivery.location.internal.listener;

import com.project.delivery.assignment.api.event.DeliveryAssignmentCreatedEvent;
import com.project.delivery.location.internal.service.ShipperLocationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DeliveryAssignmentCreatedListenerTest {

    private static final DeliveryAssignmentCreatedEvent EVENT =
            new DeliveryAssignmentCreatedEvent(1L, 2L, 3L, "ORDER-3", 4L, Instant.EPOCH);

    @Mock
    private ShipperLocationService shipperLocationService;

    @InjectMocks
    private DeliveryAssignmentCreatedListener listener;

    @Test
    void handle_removesAssignedShipperFromCandidates() {
        listener.handle(EVENT);

        verify(shipperLocationService).removeCandidateLocation(4L);
    }

    @Test
    void handle_whenRemovalFails_doesNotPropagate() {
        doThrow(new IllegalStateException("Redis unavailable"))
                .when(shipperLocationService).removeCandidateLocation(4L);

        assertDoesNotThrow(() -> listener.handle(EVENT));
    }
}
