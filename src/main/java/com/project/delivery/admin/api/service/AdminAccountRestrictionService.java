package com.project.delivery.admin.api.service;

import com.project.delivery.admin.api.dto.request.AdminBanAccountRequest;
import com.project.delivery.admin.api.dto.request.AdminSuspendAccountRequest;
import com.project.delivery.admin.api.dto.response.AdminAccountRestrictionResponse;

public interface AdminAccountRestrictionService {

    AdminAccountRestrictionResponse suspendCustomer(
            Long customerId,
            Long adminId,
            AdminSuspendAccountRequest request
    );

    AdminAccountRestrictionResponse banCustomer(
            Long customerId,
            Long adminId,
            AdminBanAccountRequest request
    );

    AdminAccountRestrictionResponse restoreCustomer(Long customerId, Long adminId);

    AdminAccountRestrictionResponse suspendShipper(
            Long shipperId,
            Long adminId,
            AdminSuspendAccountRequest request
    );

    AdminAccountRestrictionResponse banShipper(
            Long shipperId,
            Long adminId,
            AdminBanAccountRequest request
    );

    AdminAccountRestrictionResponse restoreShipper(Long shipperId, Long adminId);
}
