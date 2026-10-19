package com.project.order_and_delivery_management.payment.internal.service.refund.impl;

import com.project.order_and_delivery_management.payment.api.service.PaymentRefundFinalizationService;
import com.project.order_and_delivery_management.payment.internal.entity.Refund;
import com.project.order_and_delivery_management.payment.internal.repository.RefundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
public class PaymentRefundFinalizationServiceImpl
        implements PaymentRefundFinalizationService {

    private final RefundRepository refundRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void markProcessing(
            Long refundId,
            Instant occurredAt
    ) {
        Refund refund = lockRefund(refundId);

        if (refund.getStatus().isTerminal()) {
            return;
        }

        refund.markProcessing(occurredAt);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void markSucceeded(
            Long refundId,
            Instant occurredAt
    ) {
        Refund refund = lockRefund(refundId);

        if (refund.getStatus().isTerminal()) {
            return;
        }

        refund.markSucceeded(occurredAt);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void markManualReview(
            Long refundId,
            String reason,
            Instant occurredAt
    ) {
        Refund refund = lockRefund(refundId);

        if (refund.getStatus().isTerminal()) {
            return;
        }

        refund.markManualReview(reason, occurredAt);
    }

    private Refund lockRefund(Long refundId) {
        if (refundId == null || refundId <= 0) {
            throw new IllegalArgumentException(
                    "Refund ID must be greater than zero"
            );
        }

        return refundRepository
                .findByIdForUpdate(refundId)
                .orElseThrow(() -> new IllegalStateException(
                        "Refund for finalization does not exist"
                ));
    }
}