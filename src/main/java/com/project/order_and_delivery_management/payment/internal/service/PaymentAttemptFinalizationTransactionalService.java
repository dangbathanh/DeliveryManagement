package com.project.order_and_delivery_management.payment.internal.service;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.PaymentAttemptStatus;
import com.project.order_and_delivery_management.core.constant.PaymentProvider;
import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.order_and_delivery_management.order.api.service.OnlinePaymentOrderService;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.mapper.PaymentMapper;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.model.PaymentCheckoutResult;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentAttemptRepository;
import com.project.order_and_delivery_management.payment.internal.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PaymentAttemptFinalizationTransactionalService {

    private final OnlinePaymentOrderService orderService;
    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final PaymentMapper paymentMapper;

    @Transactional
    public PaymentAttemptReservation finalizeCheckout(
            PaymentAttemptReservation reservation,
            PaymentCheckoutResult checkout
    ) {
        Objects.requireNonNull(
                reservation,
                "Payment attempt reservation is required"
        );
        Objects.requireNonNull(
                checkout,
                "Payment checkout result is required"
        );

        LockedState state = lockAndValidate(reservation);

        /*
         * Request đồng thời khác có thể đã finalize attempt.
         * Không overwrite provider reference đã lưu.
         */
        if (state.attempt().getStatus()
                != PaymentAttemptStatus.CREATED) {
            return toReservation(state, true);
        }

        validateCheckout(reservation, checkout);

        state.attempt().markPending(
                checkout.providerPaymentLinkId(),
                checkout.checkoutUrl(),
                checkout.expiresAt()
        );

        return toReservation(state, false);
    }

    @Transactional
    public void markCreateRejected(
            PaymentAttemptReservation reservation,
            String resultCode,
            String providerMessage
    ) {
        Objects.requireNonNull(
                reservation,
                "Payment attempt reservation is required"
        );

        LockedState state = lockAndValidate(reservation);

        /*
         * Nếu flow khác đã finalize hoặc webhook/query đã xử lý,
         * không được ghi đè trạng thái.
         */
        if (state.attempt().getStatus()
                == PaymentAttemptStatus.CREATED) {
            state.attempt().markFailed(
                    resultCode,
                    providerMessage,
                    Instant.now()
            );
        }
    }

    private LockedState lockAndValidate(
            PaymentAttemptReservation reservation
    ) {
        OnlinePaymentOrderSnapshot order =
                orderService.lockForPaymentProcessing(
                        reservation.orderId()
                );

        Payment payment = paymentRepository
                .findPaymentForUpdate(reservation.paymentId())
                .orElseThrow(() -> new IllegalStateException(
                        "Reserved Payment does not exist"
                ));

        PaymentAttempt attempt = attemptRepository
                .findAttemptForUpdate(reservation.attemptId())
                .orElseThrow(() -> new IllegalStateException(
                        "Reserved Payment Attempt does not exist"
                ));

        validateStoredState(
                reservation,
                order,
                payment,
                attempt
        );

        return new LockedState(order, payment, attempt);
    }

    private void validateStoredState(
            PaymentAttemptReservation reservation,
            OnlinePaymentOrderSnapshot order,
            Payment payment,
            PaymentAttempt attempt
    ) {
        boolean paymentMatches =
                Objects.equals(
                        payment.getId(),
                        reservation.paymentId()
                )
                        && Objects.equals(
                        payment.getOrderId(),
                        order.orderId()
                )
                        && Objects.equals(
                        payment.getOrderId(),
                        reservation.orderId()
                )
                        && Objects.equals(
                        payment.getOwnerCustomerId(),
                        order.ownerCustomerId()
                )
                        && Objects.equals(
                        payment.getPayerCustomerId(),
                        order.receiverCustomerId()
                )
                        && Objects.equals(
                        payment.getGoodsAmount(),
                        order.goodsAmount()
                )
                        && Objects.equals(
                        payment.getShippingAmount(),
                        order.shippingAmount()
                )
                        && Objects.equals(
                        payment.getTotalAmount(),
                        order.totalAmount()
                )
                        && Objects.equals(
                        payment.getCurrency(),
                        order.currency()
                )
                        && BaseConstant.VND_CURRENCY.equals(
                        payment.getCurrency()
                );

        if (!paymentMatches) {
            throw new IllegalStateException(
                    "Reserved Payment does not match Order snapshot"
            );
        }

        boolean attemptMatches =
                reservation.provider() == PaymentProvider.PAYOS
                        && Objects.equals(
                        attempt.getId(),
                        reservation.attemptId()
                )
                        && Objects.equals(
                        attempt.getPaymentId(),
                        payment.getId()
                )
                        && attempt.getProvider()
                        == PaymentProvider.PAYOS;

        if (!attemptMatches) {
            throw new IllegalStateException(
                    "Reserved Payment Attempt does not match reservation"
            );
        }
    }

    private void validateCheckout(
            PaymentAttemptReservation reservation,
            PaymentCheckoutResult checkout
    ) {
        if (checkout.providerPaymentLinkId() == null
                || checkout.providerPaymentLinkId().isBlank()) {
            throw new IllegalStateException(
                    "payOS payment link ID is required"
            );
        }

        if (checkout.checkoutUrl() == null
                || checkout.checkoutUrl().isBlank()) {
            throw new IllegalStateException(
                    "payOS checkout URL is required"
            );
        }

        Instant checkoutExpiresAt = checkout.expiresAt();

        if (checkoutExpiresAt == null
                || !checkoutExpiresAt.isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "payOS checkout expiry is invalid"
            );
        }

        if (reservation.expiresAt() == null
                || checkoutExpiresAt.isAfter(
                reservation.expiresAt()
        )) {
            throw new IllegalStateException(
                    "payOS checkout exceeds payment deadline"
            );
        }
    }

    private PaymentAttemptReservation toReservation(
            LockedState state,
            boolean reused
    ) {
        return paymentMapper.toAttemptReservation(
                state.order(),
                state.payment(),
                state.attempt(),
                reused
        );
    }

    private record LockedState(
            OnlinePaymentOrderSnapshot order,
            Payment payment,
            PaymentAttempt attempt
    ) {
    }
}