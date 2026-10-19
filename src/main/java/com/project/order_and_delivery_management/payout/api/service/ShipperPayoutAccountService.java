package com.project.order_and_delivery_management.payout.api.service;

import com.project.order_and_delivery_management.payout.api.dto.request.UpdatePayoutAccountRequest;
import com.project.order_and_delivery_management.payout.api.dto.response.PayoutAccountResponse;

public interface ShipperPayoutAccountService {

    PayoutAccountResponse getAccount(Long shipperId);

    PayoutAccountResponse replaceAccount(
            Long shipperId,
            UpdatePayoutAccountRequest request
    );

    void deactivateAccount(Long shipperId);
}