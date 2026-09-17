package com.project.order_and_delivery_management.order.api.service;

import java.time.Instant;

public interface OrderCancellationParticipant {

    void participateInCancellation(
            Long orderId,
            Instant cancelledAt
    );
}