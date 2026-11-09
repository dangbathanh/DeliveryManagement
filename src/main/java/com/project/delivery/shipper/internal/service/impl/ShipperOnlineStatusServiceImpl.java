package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.dto.request.UpdateShipperOnlineStatusRequest;
import com.project.delivery.shipper.api.dto.response.ShipperOnlineStatusResponse;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.service.ShipperOnlineStatusService;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.model.ShipperAvailabilitySessionEndReason;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import com.project.delivery.shipper.internal.service.ShipperAvailabilitySessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.delivery.shipper.api.event.ShipperOnlineStatusChangedEvent;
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
    public ShipperOnlineStatusResponse getOnlineStatus(Long shipperId) {

        Shipper shipper = shipperRepository.findById(shipperId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ShipperErrorCode.SHIPPER_NOT_FOUND));

        validateActiveAccount(shipper);

        return toResponse(shipper);
    }

    @Override
    @Transactional
    public ShipperOnlineStatusResponse updateOnlineStatus(
            Long shipperId,
            UpdateShipperOnlineStatusRequest request
    ) {

        Shipper shipper = shipperRepository
                .findByIdForUpdate(shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ShipperErrorCode.SHIPPER_NOT_FOUND
                ));

        ShipperOnlineStatus previousStatus =
                shipper.getOnlineStatus();

        if (!shipper.changeOnlineStatus(request.onlineStatus())) {
            throw onlineStatusNotAllowed(
                    shipper.getAccessStatus(),
                    shipper.getOnboardingStatus()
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

    private void validateActiveAccount(Shipper shipper) {
        if (shipper.getAccessStatus() != ShipperAccessStatus.ACTIVE
                || shipper.getOnboardingStatus()
                != ShipperOnboardingStatus.APPROVED) {
            throw onlineStatusNotAllowed(
                    shipper.getAccessStatus(),
                    shipper.getOnboardingStatus()
            );
        }
    }

    private ShipperOnlineStatusResponse toResponse(Shipper shipper) {
        return new ShipperOnlineStatusResponse(shipper.getOnlineStatus());
    }

    private BusinessException onlineStatusNotAllowed(
            ShipperAccessStatus accessStatus,
            ShipperOnboardingStatus onboardingStatus
    ) {
        return new BusinessException(
                HttpStatus.FORBIDDEN,
                ShipperErrorCode.ONLINE_STATUS_NOT_ALLOWED,
                accessStatus,
                onboardingStatus
        );
    }
}
