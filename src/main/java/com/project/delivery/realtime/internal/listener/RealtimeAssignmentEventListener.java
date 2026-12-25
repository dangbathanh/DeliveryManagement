package com.project.delivery.realtime.internal.listener;

import com.project.delivery.assignment.api.event.*;
import com.project.delivery.core.constant.DeliveryAssignmentUpdateType;
import com.project.delivery.core.constant.RealtimeEventType;
import com.project.delivery.realtime.api.dto.response.RealtimeUpdateResponse;
import com.project.delivery.realtime.internal.service.RealtimeDispatchService;
import com.project.delivery.realtime.internal.service.RealtimeMessageFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class RealtimeAssignmentEventListener {

    private final RealtimeMessageFactory messageFactory;
    private final RealtimeDispatchService dispatchService;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleOfferCreated(
            DeliveryOfferCreatedEvent event
    ) {
        RealtimeUpdateResponse message =
                messageFactory.offer(
                        RealtimeEventType.OFFER_CREATED,
                        event.orderId(),
                        event.offerId(),
                        event.occurredAt()
                );

        dispatchService.sendToShipper(
                event.shipperId(),
                message
        );

        dispatchService.sendToAdmin(message);
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleOfferCancelled(
            DeliveryOfferCancelledEvent event
    ) {
        RealtimeUpdateResponse message =
                messageFactory.offer(
                        RealtimeEventType.OFFER_CANCELLED,
                        event.orderId(),
                        event.offerId(),
                        event.occurredAt()
                );

        dispatchService.sendToShipper(
                event.shipperId(),
                message
        );

        dispatchService.sendToAdmin(message);
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleAssignmentCreated(
            DeliveryAssignmentCreatedEvent event
    ) {
        RealtimeUpdateResponse message =
                messageFactory.assignment(
                        RealtimeEventType.ASSIGNMENT_CREATED,
                        event.orderId(),
                        event.assignmentId(),
                        event.occurredAt()
                );

        dispatchService.sendToShipper(
                event.shipperId(),
                message
        );

        dispatchService.sendToAdmin(message);
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleAssignmentCancelled(
            DeliveryAssignmentCancelledEvent event
    ) {
        RealtimeUpdateResponse message =
                messageFactory.assignment(
                        RealtimeEventType.ASSIGNMENT_CANCELLED,
                        event.orderId(),
                        event.assignmentId(),
                        event.occurredAt()
                );

        dispatchService.sendToShipper(
                event.shipperId(),
                message
        );

        /*
         * Customer không cần đọc chi tiết Assignment.
         * orderId trong message báo cho client tải lại Order,
         * vì Order có thể đã trở về CREATED để matching lại.
         */
        dispatchService.sendToCustomer(
                event.customerId(),
                message
        );

        dispatchService.sendToAdmin(message);
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleAssignmentUpdated(
            DeliveryAssignmentUpdatedEvent event
    ) {
        RealtimeUpdateResponse message =
                messageFactory.assignment(
                        toRealtimeEventType(event.updateType()),
                        event.orderId(),
                        event.assignmentId(),
                        event.occurredAt()
                );

        dispatchService.sendToShipper(
                event.shipperId(),
                message
        );

        dispatchService.sendToAdmin(message);
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleMatchingRetried(
            OrderMatchingRetriedEvent event
    ) {
        RealtimeUpdateResponse message =
                messageFactory.matching(
                        RealtimeEventType.MATCHING_RETRIED,
                        event.orderId(),
                        event.matchingId(),
                        event.occurredAt()
                );

        dispatchService.sendToCustomer(
                event.customerId(),
                message
        );

        dispatchService.sendToAdmin(message);
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleMatchingExhausted(
            OrderMatchingExhaustedEvent event
    ) {
        RealtimeUpdateResponse message =
                messageFactory.matching(
                        RealtimeEventType.MATCHING_EXHAUSTED,
                        event.orderId(),
                        event.matchingId(),
                        event.occurredAt()
                );

        dispatchService.sendToCustomer(
                event.customerId(),
                message
        );

        dispatchService.sendToAdmin(message);
    }

    private RealtimeEventType toRealtimeEventType(
            DeliveryAssignmentUpdateType updateType
    ) {
        return switch (updateType) {
            case PICKED_UP ->
                    RealtimeEventType.ASSIGNMENT_PICKED_UP;
            case DELIVERY_STARTED ->
                    RealtimeEventType.ASSIGNMENT_DELIVERY_STARTED;
            case DELIVERY_COMPLETED ->
                    RealtimeEventType.ASSIGNMENT_DELIVERY_COMPLETED;
            case RETURN_STARTED ->
                    RealtimeEventType.ASSIGNMENT_RETURN_STARTED;
            case RETURN_COMPLETED ->
                    RealtimeEventType.ASSIGNMENT_RETURN_COMPLETED;
        };
    }
}