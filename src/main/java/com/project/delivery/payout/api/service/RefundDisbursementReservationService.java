package com.project.delivery.payout.api.service;

import com.project.delivery.payout.api.dto.request.ReserveRefundDisbursementCommand;

public interface RefundDisbursementReservationService {

    void reserve(
            ReserveRefundDisbursementCommand command
    );
}