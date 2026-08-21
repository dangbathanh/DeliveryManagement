package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.user.api.dto.request.UpdateShipperOnlineStatusRequest;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperOnlineStatusResponse;
import com.project.order_and_delivery_management.user.api.service.ShipperOnlineStatusService;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.order_and_delivery_management.core.constant.ShipperOnlineStatus;
import com.project.order_and_delivery_management.user.api.event.ShipperOnlineStatusChangedEvent;
import org.springframework.context.ApplicationEventPublisher;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperOnlineStatusServiceImpl implements ShipperOnlineStatusService {

    private final ShipperRepository shipperRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public ShipperOnlineStatusResponse getOnlineStatus(AuthDomain domain, Long shipperId) {
        validateDomain(domain);

        Shipper shipper = shipperRepository.findById(shipperId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.SHIPPER_NOT_FOUND));

        validateActiveAccount(shipper);

        return toResponse(shipper);
    }

    @Override
    @Transactional
    public ShipperOnlineStatusResponse updateOnlineStatus(
            AuthDomain domain,
            Long shipperId,
            UpdateShipperOnlineStatusRequest request
    ) {
        validateDomain(domain);

        Shipper shipper = shipperRepository
                .findByIdForUpdate(shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.SHIPPER_NOT_FOUND
                ));

        ShipperOnlineStatus previousOnlineStatus =
                shipper.getOnlineStatus();

        if (!shipper.changeOnlineStatus(
                request.onlineStatus()
        )) {
            throw onlineStatusNotAllowed(
                    shipper.getAccountStatus()
            );
        }

        shipperRepository.saveAndFlush(shipper);

        publishOnlineStatusChangedIfNeeded(
                shipper.getId(),
                previousOnlineStatus,
                shipper.getOnlineStatus()
        );

        log.info(
                "Shipper online status updated. shipperId={}, onlineStatus={}",
                shipperId,
                shipper.getOnlineStatus()
        );

        return toResponse(shipper);
    }

    private void publishOnlineStatusChangedIfNeeded(
            Long shipperId,
            ShipperOnlineStatus previousStatus,
            ShipperOnlineStatus currentStatus
    ) {
        if (previousStatus == currentStatus) {
            return;
        }

        eventPublisher.publishEvent(
                new ShipperOnlineStatusChangedEvent(
                        shipperId,
                        currentStatus
                )
        );
    }

    private void validateDomain(AuthDomain domain) {
        if (domain != AuthDomain.SHIPPER) {
            throw new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.ACCESS_DENIED);
        }
    }

    private void validateActiveAccount(Shipper shipper) {
        if (shipper.getAccountStatus() != AccountStatus.ACTIVE) {
            throw onlineStatusNotAllowed(shipper.getAccountStatus());
        }
    }

    private ShipperOnlineStatusResponse toResponse(Shipper shipper) {
        return new ShipperOnlineStatusResponse(shipper.getOnlineStatus());
    }

    private BusinessException onlineStatusNotAllowed(AccountStatus accountStatus) {
        return new BusinessException(
                HttpStatus.FORBIDDEN,
                ErrorCode.SHIPPER_ONLINE_STATUS_NOT_ALLOWED,
                accountStatus
        );
    }
}