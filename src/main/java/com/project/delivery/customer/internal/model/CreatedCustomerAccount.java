package com.project.delivery.customer.internal.model;

import com.project.delivery.core.constant.AccountStatus;

public record CreatedCustomerAccount(
        Long customerId,
        AccountStatus accountStatus
) {
}