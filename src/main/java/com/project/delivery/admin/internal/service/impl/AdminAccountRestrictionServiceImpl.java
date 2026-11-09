package com.project.delivery.admin.internal.service.impl;

import com.project.delivery.admin.api.dto.request.AdminBanAccountRequest;
import com.project.delivery.admin.api.dto.request.AdminSuspendAccountRequest;
import com.project.delivery.admin.api.dto.response.AdminAccountRestrictionResponse;
import com.project.delivery.admin.api.service.AdminAccountRestrictionService;
import com.project.delivery.admin.internal.mapper.AdminAccountRestrictionMapper;
import com.project.delivery.customer.api.model.BanCustomerCommand;
import com.project.delivery.customer.api.model.RestoreCustomerCommand;
import com.project.delivery.customer.api.model.SuspendCustomerCommand;
import com.project.delivery.customer.api.service.CustomerRestrictionService;
import com.project.delivery.shipper.api.model.BanShipperCommand;
import com.project.delivery.shipper.api.model.RestoreShipperCommand;
import com.project.delivery.shipper.api.model.SuspendShipperCommand;
import com.project.delivery.shipper.api.service.ShipperRestrictionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminAccountRestrictionServiceImpl implements AdminAccountRestrictionService {

    private final CustomerRestrictionService customerRestrictionService;
    private final ShipperRestrictionService shipperRestrictionService;
    private final AdminAccountRestrictionMapper adminAccountRestrictionMapper;

    @Override
    public AdminAccountRestrictionResponse suspendCustomer(
            Long customerId,
            Long adminId,
            AdminSuspendAccountRequest request
    ) {
        return adminAccountRestrictionMapper.toResponse(
                customerRestrictionService.suspend(new SuspendCustomerCommand(
                        customerId,
                        adminId,
                        request.reason(),
                        request.suspendedUntil()
                ))
        );
    }

    @Override
    public AdminAccountRestrictionResponse banCustomer(
            Long customerId,
            Long adminId,
            AdminBanAccountRequest request
    ) {
        return adminAccountRestrictionMapper.toResponse(
                customerRestrictionService.ban(new BanCustomerCommand(
                        customerId,
                        adminId,
                        request.reason()
                ))
        );
    }

    @Override
    public AdminAccountRestrictionResponse restoreCustomer(Long customerId, Long adminId) {
        return adminAccountRestrictionMapper.toResponse(
                customerRestrictionService.restore(new RestoreCustomerCommand(customerId, adminId))
        );
    }

    @Override
    public AdminAccountRestrictionResponse suspendShipper(
            Long shipperId,
            Long adminId,
            AdminSuspendAccountRequest request
    ) {
        return adminAccountRestrictionMapper.toResponse(
                shipperRestrictionService.suspend(new SuspendShipperCommand(
                        shipperId,
                        adminId,
                        request.reason(),
                        request.suspendedUntil()
                ))
        );
    }

    @Override
    public AdminAccountRestrictionResponse banShipper(
            Long shipperId,
            Long adminId,
            AdminBanAccountRequest request
    ) {
        return adminAccountRestrictionMapper.toResponse(
                shipperRestrictionService.ban(new BanShipperCommand(
                        shipperId,
                        adminId,
                        request.reason()
                ))
        );
    }

    @Override
    public AdminAccountRestrictionResponse restoreShipper(Long shipperId, Long adminId) {
        return adminAccountRestrictionMapper.toResponse(
                shipperRestrictionService.restore(new RestoreShipperCommand(shipperId, adminId))
        );
    }
}
