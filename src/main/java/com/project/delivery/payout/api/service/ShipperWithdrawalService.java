package com.project.delivery.payout.api.service;

import com.project.delivery.core.model.PagedData;
import com.project.delivery.payout.api.dto.response.WithdrawalResponse;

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