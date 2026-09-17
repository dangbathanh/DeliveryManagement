package com.project.order_and_delivery_management.order.api.service;

import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentExpiryCandidate;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;

import java.time.Instant;
import java.util.List;

public interface OnlinePaymentOrderService {

    OnlinePaymentOrderSnapshot lockForOwnerPayment(
            Long orderId,
            Long ownerCustomerId
    );

    void requireNewPaymentAttemptAllowed(Long orderId);

    OnlinePaymentOrderSnapshot lockForPaymentProcessing(Long orderId);

    void confirmOnlinePayment(Long orderId);

    boolean expireOnlinePayment(
            Long orderId,
            Instant expiredAt
    );

    List<OnlinePaymentExpiryCandidate>
    findDueOnlinePaymentExpiryCandidatesAfter(
            Instant cutoff,
            Instant cursorPaymentDueAt,
            Long cursorOrderId,
            int limit
    );

    OnlinePaymentOrderSnapshot getForOwnerPayment(
            Long orderId,
            Long ownerCustomerId
    );
}