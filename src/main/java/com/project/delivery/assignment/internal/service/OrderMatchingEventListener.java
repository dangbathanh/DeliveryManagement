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
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void processRetriedMatching(OrderMatchingRetriedEvent event) {
        searchShipper(event.orderId());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void processCancelledAssignment(DeliveryAssignmentCancelledEvent event) {
        searchShipper(event.orderId());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void processRejectedOffer(DeliveryOfferRejectedEvent event) {
        searchShipper(event.orderId());
    }

    private void searchShipper(Long orderId) {
        try {
            matchingService.process(orderId);
        } catch (RuntimeException exception) {
            log.error(
                    "Order matching processing failed, scheduler will retry orderId={}",
                    orderId,
                    exception
            );
        }
    }
}
