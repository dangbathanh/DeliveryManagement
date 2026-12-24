package com.project.delivery.customer.internal.listener;

import com.project.delivery.customer.internal.event.CustomerAccessChangedEvent;
import com.project.delivery.customer.internal.service.CustomerIdentitySyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class CustomerAccessChangedListener {

    private final CustomerIdentitySyncService identitySyncService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(CustomerAccessChangedEvent event) {
        try {
            identitySyncService.synchronize(event.customerId());
        } catch (RuntimeException exception) {
            log.warn(
                    "Customer access sync is deferred to the retry job. customerId={}",
                    event.customerId(),
                    exception
            );
        }
    }
}
