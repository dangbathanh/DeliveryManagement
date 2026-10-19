package com.project.order_and_delivery_management.payment.internal.service.refund;

import com.project.order_and_delivery_management.core.constant.PaymentStatus;
import com.project.order_and_delivery_management.order.api.service.OrderCancellationParticipant;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.Refund;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentRepository;
import com.project.order_and_delivery_management.payment.internal.repository.RefundRepository;
import com.project.order_and_delivery_management.payout.api.dto.request.ReserveRefundDisbursementCommand;
import com.project.order_and_delivery_management.payout.api.service.RefundDisbursementReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Slf4j
@Service
@Order(100)
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "refund",
        name = "enabled",
        havingValue = "true"
)
public class PaymentRefundOrderCancellationParticipant
        implements OrderCancellationParticipant {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final RefundDisbursementReservationService
            disbursementReservationService;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void participateInCancellation(
            Long orderId,
            Instant cancelledAt
    ) {
        requireOrderId(orderId);

        if (cancelledAt == null) {
            throw new IllegalArgumentException(
                    "Cancellation time is required"
            );
        }

        Payment payment = paymentRepository
                .findByOrderIdForUpdate(orderId)
                .orElse(null);

        /*
         * Không có Payment hoặc Payment chưa PAID:
         * cancellation không phát sinh nghĩa vụ hoàn tiền.
         */
        if (payment == null
                || payment.getStatus() == PaymentStatus.PENDING) {
            return;
        }

        if (payment.getStatus() != PaymentStatus.PAID) {
            throw new IllegalStateException(
                    "Persisted Payment has unsupported status "
                            + payment.getStatus()
            );
        }

        Refund refund = findOrCreateRefund(
                payment,
                orderId,
                cancelledAt
        );

        disbursementReservationService.reserve(
                new ReserveRefundDisbursementCommand(
                        refund.getId(),
                        refund.getRecipientCustomerId(),
                        refund.getAmount(),
                        refund.getCurrency(),
                        refund.getRequestedAt()
                )
        );
    }

    private Refund findOrCreateRefund(
            Payment payment,
            Long orderId,
            Instant cancelledAt
    ) {
        Refund existing = refundRepository
                .findByPaymentIdForUpdate(payment.getId())
                .orElse(null);

        if (existing != null) {
            requireMatchingRefund(
                    existing,
                    payment,
                    orderId
            );
            return existing;
        }

        Refund refund = Refund.create(
                payment.getId(),
                orderId,
                payment.getPayerCustomerId(),
                payment.getShippingFeeAmount(),
                payment.getCurrency(),
                cancelledAt
        );

        refund = refundRepository.saveAndFlush(refund);

        log.info(
                "Payment refund created"
                        + " refundId={} paymentId={}"
                        + " orderId={} recipientCustomerId={}"
                        + " amount={} currency={}",
                refund.getId(),
                payment.getId(),
                orderId,
                refund.getRecipientCustomerId(),
                refund.getAmount(),
                refund.getCurrency()
        );

        return refund;
    }

    private void requireMatchingRefund(
            Refund refund,
            Payment payment,
            Long orderId
    ) {
        boolean matches =
                Objects.equals(
                        refund.getPaymentId(),
                        payment.getId()
                )
                        && Objects.equals(
                        refund.getOrderId(),
                        orderId
                )
                        && Objects.equals(
                        refund.getRecipientCustomerId(),
                        payment.getPayerCustomerId()
                )
                        && Objects.equals(
                        refund.getAmount(),
                        payment.getShippingFeeAmount()
                )
                        && Objects.equals(
                        refund.getCurrency(),
                        payment.getCurrency()
                );

        if (!matches) {
            throw new IllegalStateException(
                    "Existing Refund does not match Payment"
            );
        }
    }

    private void requireOrderId(Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be greater than zero"
            );
        }
    }
}