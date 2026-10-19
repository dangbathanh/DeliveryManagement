package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.user.api.dto.request.UpdateShipperOnlineStatusRequest;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperOnlineStatusResponse;
import com.project.order_and_delivery_management.user.api.service.ShipperOnlineStatusService;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
import com.project.order_and_delivery_management.user.internal.service.ShipperAvailabilitySessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.order_and_delivery_management.user.api.event.ShipperOnlineStatusChangedEvent;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperOnlineStatusServiceImpl implements ShipperOnlineStatusService {

    private final ShipperRepository shipperRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ShipperAvailabilitySessionService availabilitySessionService;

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

        ShipperOnlineStatus previousStatus =
                shipper.getOnlineStatus();

        if (!shipper.changeOnlineStatus(request.onlineStatus())) {
            throw onlineStatusNotAllowed(
                    shipper.getAccountStatus()
            );
        }

        ShipperOnlineStatus currentStatus =
                shipper.getOnlineStatus();

        /*
         * Idempotent no-op:
         * - Không save/flush.
         * - Không ghi session.
         * - Không publish event.
         * - Không log như transition.
         */
        if (previousStatus == currentStatus) {
            return toResponse(shipper);
        }

        Instant occurredAt =
                Instant.now().truncatedTo(ChronoUnit.MICROS);

        availabilitySessionService.recordTransition(
                shipper.getId(),
                previousStatus,
                currentStatus,
                occurredAt,
                currentStatus == ShipperOnlineStatus.OFFLINE
                        ? ShipperAvailabilitySessionEndReason.SHIPPER_REQUEST
                        : null
        );

        shipperRepository.saveAndFlush(shipper);

        eventPublisher.publishEvent(
                new ShipperOnlineStatusChangedEvent(
                        shipper.getId(),
                        currentStatus
                )
        );

        log.info(
                "Shipper online status changed shipperId={} previousStatus={} currentStatus={}",
                shipper.getId(),
                previousStatus,
                currentStatus
        );

        return toResponse(shipper);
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