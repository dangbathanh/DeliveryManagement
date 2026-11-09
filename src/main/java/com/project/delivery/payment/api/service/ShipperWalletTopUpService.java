package com.project.delivery.payment.api.service;

import com.project.delivery.payment.api.dto.response.WalletTopUpAttemptResponse;
import com.project.delivery.payment.api.dto.response.WalletTopUpResponse;

public interface ShipperWalletTopUpService {

    WalletTopUpAttemptResponse createTopUp(
            Long shipperId,
            Long amount,
            String idempotencyKey
    );

    WalletTopUpResponse getTopUp(
            Long shipperId,
            Long topUpId
    );
}