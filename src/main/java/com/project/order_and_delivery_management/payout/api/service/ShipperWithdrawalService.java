package com.project.order_and_delivery_management.payout.api.service;

import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.payout.api.dto.response.WithdrawalResponse;

public interface ShipperWithdrawalService {

    WithdrawalResponse createWithdrawal(
            Long shipperId,
            Long amount,
            String idempotencyKey
    );

    WithdrawalResponse getWithdrawal(
            Long shipperId,
            Long withdrawalId
    );

    PagedData<WithdrawalResponse> getWithdrawals(
            Long shipperId,
            int page,
            int size
    );
}