package com.project.order_and_delivery_management.payment.internal.mapper;

import com.project.order_and_delivery_management.payment.api.dto.response.PaymentAttemptSummaryResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.WalletTopUpAttemptResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.WalletTopUpResponse;
import com.project.order_and_delivery_management.payment.internal.entity.PaymentAttempt;
import com.project.order_and_delivery_management.payment.internal.entity.WalletTopUp;
import com.project.order_and_delivery_management.payment.internal.model.WalletTopUpAttemptReservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface WalletTopUpMapper {

    @Mapping(target = "topUpId", source = "topUp.id")
    @Mapping(target = "shipperId", source = "topUp.shipperId")
    @Mapping(target = "topUpStatus", source = "topUp.status")
    @Mapping(target = "attemptId", source = "attempt.id")
    @Mapping(target = "provider", source = "attempt.provider")
    @Mapping(target = "attemptStatus", source = "attempt.status")
    @Mapping(
            target = "providerPaymentLinkId",
            source = "attempt.providerPaymentLinkId"
    )
    @Mapping(target = "checkoutUrl", source = "attempt.checkoutUrl")
    @Mapping(target = "amount", source = "topUp.amount")
    @Mapping(target = "currency", source = "topUp.currency")
    @Mapping(target = "paidAt", source = "topUp.paidAt")
    @Mapping(target = "expiresAt", source = "attempt.expiresAt")
    @Mapping(target = "reused", source = "reused")
    WalletTopUpAttemptReservation toAttemptReservation(
            WalletTopUp topUp,
            PaymentAttempt attempt,
            boolean reused
    );

    WalletTopUpAttemptResponse toAttemptResponse(
            WalletTopUpAttemptReservation reservation
    );

    @Mapping(target = "attemptId", source = "id")
    @Mapping(target = "attemptStatus", source = "status")
    PaymentAttemptSummaryResponse toAttemptSummaryResponse(
            PaymentAttempt attempt
    );

    @Mapping(target = "topUpId", source = "topUp.id")
    @Mapping(target = "topUpStatus", source = "topUp.status")
    @Mapping(target = "amount", source = "topUp.amount")
    @Mapping(target = "currency", source = "topUp.currency")
    @Mapping(target = "paidAt", source = "topUp.paidAt")
    @Mapping(target = "latestAttempt", source = "attempt")
    WalletTopUpResponse toTopUpResponse(
            WalletTopUp topUp,
            PaymentAttempt attempt
    );

}