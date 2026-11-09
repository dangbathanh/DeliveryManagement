package com.project.delivery.payout.api.service;

import com.project.delivery.payout.api.dto.request.UpdatePayoutAccountRequest;
import com.project.delivery.payout.api.dto.response.PayoutAccountResponse;

public interface ShipperPayoutAccountService {

    PayoutAccountResponse getAccount(Long shipperId);

    PayoutAccountResponse replaceAccount(
            Long shipperId,
            UpdatePayoutAccountRequest request
    );

    void deactivateAccount(Long shipperId);
}