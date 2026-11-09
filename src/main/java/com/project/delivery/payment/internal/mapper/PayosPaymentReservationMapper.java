package com.project.delivery.payment.internal.mapper;

import com.project.delivery.payment.internal.model.PaymentAttemptReservation;
import com.project.delivery.payment.internal.model.PayosPaymentReservation;
import com.project.delivery.payment.internal.model.WalletTopUpAttemptReservation;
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