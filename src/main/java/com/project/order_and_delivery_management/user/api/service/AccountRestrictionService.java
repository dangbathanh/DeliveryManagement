package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.user.api.dto.request.BanAccountRequest;
import com.project.order_and_delivery_management.user.api.dto.request.SuspendAccountRequest;
import com.project.order_and_delivery_management.user.api.dto.response.AccountRestrictionResponse;

public interface AccountRestrictionService {

    AccountRestrictionResponse suspend(AuthDomain domain, Long accountId, Long adminId, SuspendAccountRequest request);

    AccountRestrictionResponse ban(AuthDomain domain, Long accountId, Long adminId, BanAccountRequest request);

    AccountRestrictionResponse restore(AuthDomain domain, Long accountId, Long adminId);
}