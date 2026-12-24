package com.project.delivery.shipper.internal.listener;

import com.project.delivery.shipper.internal.event.ShipperAccessChangedEvent;
import com.project.delivery.shipper.internal.service.ShipperIdentitySyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ShipperAccessChangedListener {

    private final ShipperIdentitySyncService identitySyncService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(ShipperAccessChangedEvent event) {
        try {
            identitySyncService.synchronize(event.shipperId());
        } catch (RuntimeException exception) {
            log.warn(
                    "Shipper access sync is deferred to the retry job. shipperId={}",
                    event.shipperId(),
                    exception
            );
        }
    }
}
