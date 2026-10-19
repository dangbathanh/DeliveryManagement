package com.project.order_and_delivery_management.payment.internal.mapper;

import com.project.order_and_delivery_management.payment.internal.model.PaymentAttemptReservation;
import com.project.order_and_delivery_management.payment.internal.model.PayosPaymentReservation;
import com.project.order_and_delivery_management.payment.internal.model.WalletTopUpAttemptReservation;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PayosPaymentReservationMapper {

    PayosPaymentReservation fromShippingFee(
            PaymentAttemptReservation reservation
    );

    PayosPaymentReservation fromWalletTopUp(
            WalletTopUpAttemptReservation reservation
    );
}