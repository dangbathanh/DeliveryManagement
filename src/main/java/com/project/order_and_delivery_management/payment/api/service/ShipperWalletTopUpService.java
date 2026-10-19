package com.project.order_and_delivery_management.payment.api.service;

import com.project.order_and_delivery_management.payment.api.dto.response.WalletTopUpAttemptResponse;
import com.project.order_and_delivery_management.payment.api.dto.response.WalletTopUpResponse;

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