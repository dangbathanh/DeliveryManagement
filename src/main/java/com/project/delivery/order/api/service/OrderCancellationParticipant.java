package com.project.delivery.order.api.service;

import java.time.Instant;

public interface OrderCancellationParticipant {

    void participateInCancellation(
            Long orderId,
            Instant cancelledAt
    );
}