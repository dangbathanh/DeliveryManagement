package com.project.order_and_delivery_management.payout.api.service;

import com.project.order_and_delivery_management.payout.api.dto.request.UpdateCustomerRefundAccountRequest;
import com.project.order_and_delivery_management.payout.api.dto.response.CustomerRefundAccountResponse;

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