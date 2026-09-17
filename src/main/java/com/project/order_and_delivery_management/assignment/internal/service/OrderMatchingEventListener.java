package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentCancelledEvent;
import com.project.order_and_delivery_management.assignment.api.event.OrderMatchingRetriedEvent;
import com.project.order_and_delivery_management.order.api.event.OrderCreatedEvent;
import com.project.order_and_delivery_management.order.api.event.OrderPaymentConfirmedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderMatchingEventListener {

    private final OrderMatchingInitializationService
            initializationService;

    private final OrderMatchingService matchingService;

    @TransactionalEventListener(
            phase = TransactionPhase.BEFORE_COMMIT
    )
    public void initializeForCreatedOrder(
            OrderCreatedEvent event
    ) {
        initializationService.initialize(
                event.orderId(),
                Instant.now()
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.BEFORE_COMMIT
    )
    public void initializeForPaymentConfirmedOrder(
            OrderPaymentConfirmedEvent event
    ) {
        initializationService.initialize(
                event.orderId(),
                Instant.now()
        );
    }

    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void processCreatedOrder(
            OrderCreatedEvent event
    ) {
        processAfterCommit(event.orderId());
    }

    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void processPaymentConfirmedOrder(
            OrderPaymentConfirmedEvent event
    ) {
        processAfterCommit(event.orderId());
    }

    private void processAfterCommit(Long orderId) {
        try {
            matchingService.processByOrderId(orderId);
        } catch (RuntimeException exception) {
            /*
             * Không rollback được transaction Order đã commit.
             * Matching còn nextAttemptAt để scheduler phục hồi.
             */
            log.error(
                    "Order matching event processing failed orderId={}",
                    orderId,
                    exception
            );
        }
    }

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

}