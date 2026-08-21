package com.project.order_and_delivery_management.location.internal.listener;

import com.project.order_and_delivery_management.core.constant.ShipperOnlineStatus;
import com.project.order_and_delivery_management.location.internal.service.ShipperLocationService;
import com.project.order_and_delivery_management.user.api.event.ShipperOnlineStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ShipperOnlineStatusChangedListener {

    private final ShipperLocationService shipperLocationService;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handle(
            ShipperOnlineStatusChangedEvent event
    ) {
        if (event.onlineStatus()
                != ShipperOnlineStatus.OFFLINE) {
            return;
        }

        try {
            shipperLocationService.removeCandidateLocation(
                    event.shipperId()
            );
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to remove Shipper candidate location after online status changed. shipperId={}",
                    event.shipperId(),
                    exception
            );
        }
    }
}