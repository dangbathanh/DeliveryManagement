package com.project.order_and_delivery_management.payout.api.service;

import com.project.order_and_delivery_management.payout.api.dto.request.ReserveRefundDisbursementCommand;

public interface RefundDisbursementReservationService {

    void reserve(
            ReserveRefundDisbursementCommand command
    );
}