package com.project.delivery.location.internal.listener;

import com.project.delivery.assignment.api.event.DeliveryAssignmentCreatedEvent;
import com.project.delivery.location.internal.service.ShipperLocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeliveryAssignmentCreatedListener {

    private final ShipperLocationService shipperLocationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(DeliveryAssignmentCreatedEvent event) {
        try {
            shipperLocationService.removeCandidateLocation(event.shipperId());
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to remove busy Shipper candidate location. shipperId={}",
                    event.shipperId(),
                    exception
            );
        }
    }
}
