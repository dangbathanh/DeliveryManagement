package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.DeliveryAssignmentCancelledEvent;
import com.project.delivery.assignment.api.event.OrderMatchingRetriedEvent;
import com.project.delivery.assignment.internal.event.DeliveryOfferRejectedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderMatchingEventListener {

    private final OrderMatchingService matchingService;

    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void processRetriedMatching(
            OrderMatchingRetriedEvent event
    ) {
        processAfterCommit(event.orderId());
    }

    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void processCancelledAssignment(
            DeliveryAssignmentCancelledEvent event
    ) {
        processAfterCommit(event.orderId());
    }

    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void processRejectedOffer(
            DeliveryOfferRejectedEvent event
    ) {
        try {
            matchingService.process(
                    event.matchingId(),
                    event.orderId()
            );
        } catch (RuntimeException exception) {
            log.error(
                    "Order matching after Offer rejection failed, scheduler will retry matchingId={} orderId={}",
                    event.matchingId(),
                    event.orderId(),
                    exception
            );
        }
    }

    private void processAfterCommit(Long orderId) {
        try {
            matchingService.processByOrderId(orderId);
        } catch (RuntimeException exception) {
            log.error(
                    "Order matching event processing failed orderId={}",
                    orderId,
                    exception
            );
        }
    }

}
