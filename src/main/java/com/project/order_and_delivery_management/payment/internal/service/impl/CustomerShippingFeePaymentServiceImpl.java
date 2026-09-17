package com.project.order_and_delivery_management.payment.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.exception.PaymentProviderException;
import com.project.order_and_delivery_management.payment.api.dto.response.PaymentAttemptResponse;
import com.project.order_and_delivery_management.payment.api.service.CustomerShippingFeePaymentService;
import com.project.order_and_delivery_management.payment.internal.client.PayosPaymentClient;
import com.project.order_and_delivery_management.payment.internal.mapper.PaymentMapper;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.model.PaymentCheckoutResult;
import com.project.order_and_delivery_management.payment.internal.service.PaymentAttemptFinalizationTransactionalService;
import com.project.order_and_delivery_management.payment.internal.service.PaymentAttemptReconciliationService;
import com.project.order_and_delivery_management.payment.internal.service.PaymentAttemptReservationTransactionalService;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.PaymentStatus;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.order_and_delivery_management.order.api.service.OnlinePaymentOrderService;
import com.project.order_and_delivery_management.payment.api.dto.response.ShippingFeePaymentResponse;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerShippingFeePaymentServiceImpl
        implements CustomerShippingFeePaymentService {

    private final PaymentAttemptReservationTransactionalService
            reservationService;
    private final PayosPaymentClient paymentClient;
    private final PaymentAttemptFinalizationTransactionalService
            finalizationService;
    private final PaymentAttemptReconciliationService
            reconciliationService;
    private final OnlinePaymentOrderService orderService;
    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final PaymentMapper paymentMapper;

    @Override
    public PaymentAttemptResponse createPaymentAttempt(
            Long ownerCustomerId,
            Long orderId,
            String idempotencyKey
    ) {
        PaymentAttemptReservation reservation =
                reservationService.reserve(
                        orderId,
                        ownerCustomerId,
                        idempotencyKey
                );

        if (reservation.attemptStatus()
                != PaymentAttemptStatus.CREATED) {
            return replayReservation(reservation);
        }

        if (reservation.reused()) {
            PaymentAttemptReservation reconciled =
                    reconciliationService.reconcile(
                            reservation
                    );

            return replayReservation(reconciled);
        }

        PaymentCheckoutResult checkout;

        try {
            /*
             * HTTP call chạy ngoài database transaction.
             */
            checkout = paymentClient.createPaymentLink(
                    reservation
            );
        } catch (PaymentProviderException exception) {
            if (!exception.isOutcomeUncertain()) {
                finalizationService.markCreateRejected(
                        reservation,
                        "CREATE_REJECTED",
                        exception.getMessage()
                );
            }

            throw exception;
        }

        PaymentAttemptReservation finalized =
                finalizationService.finalizeCheckout(
                        reservation,
                        checkout
                );

        log.info(
                "Payment attempt checkout created"
                        + " orderId={} paymentId={}"
                        + " attemptId={} status={} reused={}",
                finalized.orderId(),
                finalized.paymentId(),
                finalized.attemptId(),
                finalized.attemptStatus(),
                finalized.reused()
        );

        return paymentMapper.toPaymentAttemptResponse(
                finalized
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ShippingFeePaymentResponse getPayment(
            Long ownerCustomerId,
            Long orderId
    ) {
        OnlinePaymentOrderSnapshot order =
                orderService.getForOwnerPayment(
                        orderId,
                        ownerCustomerId
                );

        Payment payment = paymentRepository
                .findByOrderId(orderId)
                .orElse(null);

        if (payment == null) {
            return paymentMapper
                    .toUnpaidShippingFeePaymentResponse(order);
        }

        validatePaymentSnapshot(order, payment);

        PaymentAttempt latestAttempt = attemptRepository
                .findFirstByPaymentIdOrderByIdDesc(payment.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "Payment has no Payment Attempt"
                ));

        return paymentMapper.toShippingFeePaymentResponse(
                order,
                payment,
                latestAttempt
        );
    }

    private void validatePaymentSnapshot(
            OnlinePaymentOrderSnapshot order,
            Payment payment
    ) {
        boolean matches =
                Objects.equals(
                        payment.getOrderId(),
                        order.orderId()
                )
                        && Objects.equals(
                        payment.getPayerCustomerId(),
                        order.payerCustomerId()
                )
                        && Objects.equals(
                        payment.getShippingFeeAmount(),
                        order.shippingFeeAmount()
                )
                        && Objects.equals(
                        payment.getCurrency(),
                        order.currency()
                )
                        && BaseConstant.VND_CURRENCY.equals(
                        payment.getCurrency()
                )
                        && (payment.getStatus() == PaymentStatus.PENDING
                        || payment.getStatus() == PaymentStatus.PAID);

        if (!matches) {
            throw new IllegalStateException(
                    "Payment does not match Order shipping fee snapshot"
            );
        }
    }

    private PaymentAttemptResponse replayReservation(
            PaymentAttemptReservation reservation
    ) {
        validateReplayableReservation(reservation);

        log.info(
                "Payment attempt replayed"
                        + " orderId={} paymentId={}"
                        + " attemptId={} status={}",
                reservation.orderId(),
                reservation.paymentId(),
                reservation.attemptId(),
                reservation.attemptStatus()
        );

        return paymentMapper.toPaymentAttemptResponse(
                reservation
        );
    }

    private void validateReplayableReservation(
            PaymentAttemptReservation reservation
    ) {
        if (reservation.attemptStatus()
                == PaymentAttemptStatus.PENDING
                && (reservation.checkoutUrl() == null
                || reservation.checkoutUrl().isBlank())) {
            throw new IllegalStateException(
                    "Pending Payment Attempt has no checkout URL"
            );
        }
    }
}