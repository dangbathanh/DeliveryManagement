package com.project.order_and_delivery_management.realtime.internal.listener;

import com.project.order_and_delivery_management.core.constant.RealtimeEventType;
import com.project.order_and_delivery_management.order.api.event.*;
import com.project.order_and_delivery_management.realtime.api.dto.response.RealtimeUpdateResponse;
import com.project.order_and_delivery_management.realtime.internal.service.RealtimeDispatchService;
import com.project.order_and_delivery_management.realtime.internal.service.RealtimeMessageFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class RealtimeOrderEventListener {

    private final RealtimeMessageFactory messageFactory;
    private final RealtimeDispatchService dispatchService;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleOrderCreated(
            OrderCreatedEvent event
    ) {
        dispatchOrderUpdate(
                RealtimeEventType.ORDER_CREATED,
                event.orderId(),
                event.customerId(),
                event.receiverCustomerId(),
                event.occurredAt()
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePaymentConfirmed(
            OrderPaymentConfirmedEvent event
    ) {
        dispatchOrderUpdate(
                RealtimeEventType.ORDER_PAYMENT_CONFIRMED,
                event.orderId(),
                event.customerId(),
                event.receiverCustomerId(),
                event.occurredAt()
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleOrderCancelled(
            OrderCancelledEvent event
    ) {
        dispatchOrderUpdate(
                RealtimeEventType.ORDER_CANCELLED,
                event.orderId(),
                event.customerId(),
                event.receiverCustomerId(),
                event.occurredAt()
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleOrderAssigned(
            OrderAssignedEvent event
    ) {
        dispatchOrderUpdate(
                RealtimeEventType.ORDER_ASSIGNED,
                event.orderId(),
                event.customerId(),
                event.receiverCustomerId(),
                event.occurredAt()
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleOrderPickedUp(
            OrderPickedUpEvent event
    ) {
        dispatchOrderUpdate(
                RealtimeEventType.ORDER_PICKED_UP,
                event.orderId(),
                event.customerId(),
                event.receiverCustomerId(),
                event.occurredAt()
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleDeliveryStarted(
            OrderDeliveryStartedEvent event
    ) {
        dispatchOrderUpdate(
                RealtimeEventType.ORDER_DELIVERY_STARTED,
                event.orderId(),
                event.customerId(),
                event.receiverCustomerId(),
                event.occurredAt()
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleDelivered(
            OrderDeliveredEvent event
    ) {
        dispatchOrderUpdate(
                RealtimeEventType.ORDER_DELIVERED,
                event.orderId(),
                event.customerId(),
                event.receiverCustomerId(),
                event.occurredAt()
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleReturnStarted(
            OrderReturnStartedEvent event
    ) {
        dispatchOrderUpdate(
                RealtimeEventType.ORDER_RETURN_STARTED,
                event.orderId(),
                event.customerId(),
                event.receiverCustomerId(),
                event.occurredAt()
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleReturned(
            OrderReturnedEvent event
    ) {
        dispatchOrderUpdate(
                RealtimeEventType.ORDER_RETURNED,
                event.orderId(),
                event.customerId(),
                event.receiverCustomerId(),
                event.occurredAt()
        );
    }

    private void dispatchOrderUpdate(
            RealtimeEventType eventType,
            Long orderId,
            Long customerId,
            Long receiverCustomerId,
            java.time.Instant occurredAt
    ) {
        RealtimeUpdateResponse message =
                messageFactory.order(
                        eventType,
                        orderId,
                        occurredAt
                );

        dispatchService.sendToCustomers(
                customerId,
                receiverCustomerId,
                message
        );

        dispatchService.sendToAdmin(message);
    }
}