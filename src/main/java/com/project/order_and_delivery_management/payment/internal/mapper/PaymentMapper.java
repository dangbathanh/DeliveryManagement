package com.project.order_and_delivery_management.payment.internal.mapper;

import com.project.order_and_delivery_management.order.api.dto.response.OnlinePaymentOrderSnapshot;
import com.project.order_and_delivery_management.payment.api.dto.response.PaymentAttemptResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.PaymentAttemptSummaryResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.ShippingFeePaymentResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.ShippingFeeRefundSummaryResponse;
import com.project.order_and_delivery_management.payment.internal.entity.Payment;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.entity.Refund;
import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "orderId", source = "order.orderId")
    @Mapping(target = "orderCode", source = "order.orderCode")
    @Mapping(target = "paymentId", source = "payment.id")
    @Mapping(target = "attemptId", source = "attempt.id")
    @Mapping(target = "provider", source = "attempt.provider")
    @Mapping(target = "attemptStatus", source = "attempt.status")
    @Mapping(
            target = "providerPaymentLinkId",
            source = "attempt.providerPaymentLinkId"
    )
    @Mapping(target = "checkoutUrl", source = "attempt.checkoutUrl")
    @Mapping(target = "amount", source = "payment.shippingFeeAmount")
    @Mapping(target = "currency", source = "payment.currency")
    @Mapping(target = "expiresAt", source = "attempt.expiresAt")
    @Mapping(target = "reused", source = "reused")
    PaymentAttemptReservation toAttemptReservation(
            OnlinePaymentOrderSnapshot order,
            Payment payment,
            PaymentAttempt attempt,
            boolean reused
    );

    @Mapping(target = "attemptId", source = "id")
    @Mapping(target = "attemptStatus", source = "status")
    PaymentAttemptSummaryResponse toPaymentAttemptSummaryResponse(
            PaymentAttempt attempt
    );

    @Mapping(target = "orderId", source = "order.orderId")
    @Mapping(target = "orderCode", source = "order.orderCode")
    @Mapping(target = "paymentId", source = "payment.id")
    @Mapping(target = "paymentStatus", source = "payment.status")
    @Mapping(
            target = "shippingFeeAmount",
            source = "payment.shippingFeeAmount"
    )
    @Mapping(target = "currency", source = "payment.currency")
    @Mapping(target = "paymentDueAt", source = "order.paymentDueAt")
    @Mapping(target = "paidAt", source = "payment.paidAt")
    @Mapping(target = "latestAttempt", source = "attempt")
    @Mapping(target = "refund", source = "refund")
    ShippingFeePaymentResponse toShippingFeePaymentResponse(
            OnlinePaymentOrderSnapshot order,
            Payment payment,
            PaymentAttempt attempt,
            Refund refund
    );

    @Mapping(target = "orderId", source = "orderId")
    @Mapping(target = "orderCode", source = "orderCode")
    @Mapping(target = "paymentId", ignore = true)
    @Mapping(target = "paymentStatus", constant = "UNPAID")
    @Mapping(
            target = "shippingFeeAmount",
            source = "shippingFeeAmount"
    )
    @Mapping(target = "currency", source = "currency")
    @Mapping(target = "paymentDueAt", source = "paymentDueAt")
    @Mapping(target = "paidAt", ignore = true)
    @Mapping(target = "latestAttempt", ignore = true)
    @Mapping(target = "refund", ignore = true)
    ShippingFeePaymentResponse toUnpaidShippingFeePaymentResponse(
            OnlinePaymentOrderSnapshot order
    );

    @Mapping(
            target = "shippingFeeAmount",
            source = "amount"
    )
    PaymentAttemptResponse toPaymentAttemptResponse(
            PaymentAttemptReservation reservation
    );

    @Mapping(target = "refundId", source = "id")
    ShippingFeeRefundSummaryResponse
    toShippingFeeRefundSummaryResponse(
            Refund refund
    );


}