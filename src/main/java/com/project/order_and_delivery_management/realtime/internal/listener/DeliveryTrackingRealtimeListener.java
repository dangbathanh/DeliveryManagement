package com.project.order_and_delivery_management.realtime.internal.listener;

import com.project.order_and_delivery_management.realtime.api.dto.response.DeliveryTrackingRealtimeResponse;
import com.project.order_and_delivery_management.realtime.internal.service.DeliveryTrackingRealtimeDispatchService;
import com.project.order_and_delivery_management.tracking.api.event.DeliveryTrackingLocationUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DeliveryTrackingRealtimeListener {

    private final DeliveryTrackingRealtimeDispatchService dispatchService;

    @EventListener
    public void handle(
            DeliveryTrackingLocationUpdatedEvent event
    ) {
        DeliveryTrackingRealtimeResponse message =
                new DeliveryTrackingRealtimeResponse(
                        UUID.randomUUID(),
                        event.orderId(),
                        event.assignmentId(),
                        event.latitude(),
                        event.longitude(),
                        event.accuracyMeters(),
                        event.capturedAt(),
                        event.receivedAt(),
                        event.expiresAt()
                );

        dispatchService.sendToCustomers(
                event.customerId(),
                event.receiverCustomerId(),
                message
        );
    }
}