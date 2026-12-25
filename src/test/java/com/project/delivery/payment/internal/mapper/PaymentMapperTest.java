package com.project.delivery.payment.internal.mapper;

import com.project.delivery.core.constant.PaymentAttemptStatus;
import com.project.delivery.core.constant.PaymentProvider;
import com.project.delivery.core.constant.PaymentStatus;
import com.project.delivery.core.constant.RefundStatus;
import com.project.delivery.core.constant.WalletTopUpStatus;
import com.project.delivery.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.delivery.payment.api.dto.response.PaymentAttemptResponse;
import com.project.delivery.payment.api.dto.response.PaymentAttemptSummaryResponse;
import com.project.delivery.payment.api.dto.response.ShippingFeePaymentResponse;
import com.project.delivery.payment.api.dto.response.ShippingFeeRefundSummaryResponse;
import com.project.delivery.payment.api.dto.response.WalletTopUpAttemptResponse;
import com.project.delivery.payment.internal.entity.Payment;
import com.project.delivery.payment.internal.entity.PaymentAttempt;
import com.project.delivery.payment.internal.entity.Refund;
import com.project.delivery.payment.internal.model.PaymentAttemptReservation;
import com.project.delivery.payment.internal.model.WalletTopUpAttemptReservation;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentMapperTest {

    private static final Instant NOW = Instant.parse("2026-12-25T03:00:00Z");
    private static final Instant DUE_AT = NOW.plusSeconds(900);
    private static final String CHECKOUT_URL = "https://checkout.example.test/5";

    private final PaymentMapper mapper = Mappers.getMapper(PaymentMapper.class);
    private final WalletTopUpMapper topUpMapper = Mappers.getMapper(WalletTopUpMapper.class);
    private final OnlinePaymentOrderSnapshot order =
            new OnlinePaymentOrderSnapshot(1L, "CODE-1", 2L, 30_000L, "VND", DUE_AT);

    @Test
    void toShippingFeePaymentResponse_returnsPaymentAttemptAndRefund() {
        Payment payment = Payment.builder()
                .status(PaymentStatus.PAID)
                .shippingFeeAmount(30_000L)
                .paidAt(NOW)
                .build();
        PaymentAttempt attempt = PaymentAttempt.builder()
                .status(PaymentAttemptStatus.SUCCEEDED)
                .checkoutUrl(CHECKOUT_URL)
                .expiresAt(DUE_AT)
                .completedAt(NOW)
                .build();
        attempt.setId(5L);
        Refund refund = Refund.create(4L, 1L, 2L, 30_000L, "VND", NOW);

        assertEquals(
                new ShippingFeePaymentResponse(
                        PaymentStatus.PAID,
                        30_000L,
                        DUE_AT,
                        NOW,
                        new PaymentAttemptSummaryResponse(
                                5L, PaymentAttemptStatus.SUCCEEDED, CHECKOUT_URL, DUE_AT, NOW),
                        new ShippingFeeRefundSummaryResponse(RefundStatus.PENDING, 30_000L, NOW, null, null, null)
                ),
                mapper.toShippingFeePaymentResponse(order, payment, attempt, refund)
        );
    }

    @Test
    void toUnpaidShippingFeePaymentResponse_usesOrderAmount() {
        assertEquals(
                new ShippingFeePaymentResponse(PaymentStatus.UNPAID, 30_000L, DUE_AT, null, null, null),
                mapper.toUnpaidShippingFeePaymentResponse(order)
        );
    }

    @Test
    void attemptResponses_useAttemptStatus() {
        PaymentAttemptReservation payment = new PaymentAttemptReservation(
                1L, "CODE-1", 4L, 5L, PaymentProvider.PAYOS, PaymentAttemptStatus.PENDING, "link", CHECKOUT_URL,
                30_000L, "VND", DUE_AT, true);
        WalletTopUpAttemptReservation topUp = new WalletTopUpAttemptReservation(
                7L, 3L, WalletTopUpStatus.PENDING, 6L, PaymentProvider.PAYOS, PaymentAttemptStatus.CREATED, "link",
                CHECKOUT_URL, 50_000L, "VND", null, DUE_AT, false);

        assertEquals(
                new PaymentAttemptResponse(5L, PaymentAttemptStatus.PENDING, CHECKOUT_URL, DUE_AT),
                mapper.toPaymentAttemptResponse(payment));
        assertEquals(
                new WalletTopUpAttemptResponse(7L, 6L, PaymentAttemptStatus.CREATED, CHECKOUT_URL, DUE_AT),
                topUpMapper.toAttemptResponse(topUp));
    }
}
