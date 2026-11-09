package com.project.delivery.payout.api.service;

import com.project.delivery.payout.api.dto.request.UpdateCustomerRefundAccountRequest;
import com.project.delivery.payout.api.dto.response.CustomerRefundAccountResponse;

public interface CustomerRefundAccountService {

    CustomerRefundAccountResponse getAccount(
            Long customerId
    );

    CustomerRefundAccountResponse replaceAccount(
            Long customerId,
            UpdateCustomerRefundAccountRequest request
    );

    void deactivateAccount(Long customerId);
}