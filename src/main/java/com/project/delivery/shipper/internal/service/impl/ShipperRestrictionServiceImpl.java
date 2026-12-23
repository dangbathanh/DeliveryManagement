package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.model.ShipperAvailabilitySessionEndReason;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.shipper.api.event.ShipperOnlineStatusChangedEvent;
import com.project.delivery.shipper.api.model.BanShipperCommand;
import com.project.delivery.shipper.api.model.RestoreShipperCommand;
import com.project.delivery.shipper.api.model.ShipperRestrictionResult;
import com.project.delivery.shipper.api.model.SuspendShipperCommand;
import com.project.delivery.shipper.api.service.ShipperRestrictionService;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.event.ShipperAccessChangedEvent;
import com.project.delivery.shipper.internal.mapper.ShipperRestrictionMapper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import com.project.delivery.shipper.internal.service.ShipperAvailabilitySessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperRestrictionServiceImpl
        implements ShipperRestrictionService {

    private final ShipperRepository shipperRepository;
    private final ShipperRestrictionMapper shipperRestrictionMapper;
    private final AccessTokenRevocationService accessTokenRevocationService;
    private final ApplicationEventPublisher eventPublisher;
    private final ShipperAvailabilitySessionService availabilitySessionService;

    @Override
    @Transactional
    public ShipperRestrictionResult suspend(SuspendShipperCommand command) {
        Instant now = Instant.now();

        if (!command.suspendedUntil().isAfter(now)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.ACCOUNT_SUSPENSION_UNTIL_INVALID
            );
        }

        Shipper shipper = loadShipperForUpdate(command.shipperId());
        shipper.restoreExpiredSuspension(now);

        ShipperOnlineStatus previousOnlineStatus = shipper.getOnlineStatus();

        if (!shipper.suspend(
                command.suspendedUntil(),
                command.reason().trim(),
                command.adminId(),
                now
        )) {
            throw invalidTransition(shipper);
        }

        recordAvailabilityTransitionIfNeeded(
                shipper,
                previousOnlineStatus,
                now,
                ShipperAvailabilitySessionEndReason.ACCOUNT_SUSPENDED
        );

        shipperRepository.saveAndFlush(shipper);
        revokeAccessTokens(shipper.getId(), now);
        publishAccessChanged(shipper.getId());
        publishOnlineStatusChangedIfNeeded(shipper, previousOnlineStatus);

        log.info(
                "Shipper suspended. shipperId={}, adminId={}, suspendedUntil={}",
                shipper.getId(),
                command.adminId(),
                shipper.getSuspendedUntil()
        );

        return shipperRestrictionMapper.toResult(shipper);
    }

    @Override
    @Transactional
    public ShipperRestrictionResult ban(BanShipperCommand command) {
        Instant now = Instant.now();
        Shipper shipper = loadShipperForUpdate(command.shipperId());

        shipper.restoreExpiredSuspension(now);

        ShipperOnlineStatus previousOnlineStatus = shipper.getOnlineStatus();

        if (!shipper.ban(
                command.reason().trim(),
                command.adminId(),
                now
        )) {
            throw invalidTransition(shipper);
        }

        recordAvailabilityTransitionIfNeeded(
                shipper,
                previousOnlineStatus,
                now,
                ShipperAvailabilitySessionEndReason.ACCOUNT_BANNED
        );

        shipperRepository.saveAndFlush(shipper);
        revokeAccessTokens(shipper.getId(), now);
        publishAccessChanged(shipper.getId());
        publishOnlineStatusChangedIfNeeded(shipper, previousOnlineStatus);

        log.info(
                "Shipper banned. shipperId={}, adminId={}",
                shipper.getId(),
                command.adminId()
        );

        return shipperRestrictionMapper.toResult(shipper);
    }

    @Override
    @Transactional
    public ShipperRestrictionResult restore(RestoreShipperCommand command) {
        Instant now = Instant.now();
        Shipper shipper = loadShipperForUpdate(command.shipperId());

        boolean expiredSuspensionRestored =
                shipper.restoreExpiredSuspension(now);

        if (!expiredSuspensionRestored && !shipper.restore()) {
            throw invalidTransition(shipper);
        }

        shipperRepository.saveAndFlush(shipper);
        publishAccessChanged(shipper.getId());

        log.info(
                "Shipper restriction restored. shipperId={}, adminId={}",
                shipper.getId(),
                command.adminId()
        );

        return shipperRestrictionMapper.toResult(shipper);
    }

    private Shipper loadShipperForUpdate(Long shipperId) {
        return shipperRepository.findByIdForUpdate(shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ShipperErrorCode.SHIPPER_NOT_FOUND
                ));
    }

    private void revokeAccessTokens(Long shipperId, Instant revokedAt) {
        accessTokenRevocationService.revokeIssuedBefore(
                AccountType.SHIPPER,
                shipperId,
                revokedAt
        );
    }

    private void publishAccessChanged(Long shipperId) {
        eventPublisher.publishEvent(new ShipperAccessChangedEvent(shipperId));
    }

    private BusinessException invalidTransition(Shipper shipper) {
        return new BusinessException(
                HttpStatus.CONFLICT,
                ErrorCode.ACCOUNT_STATUS_TRANSITION_INVALID,
                shipper.getAccessStatus(),
                shipper.getOnboardingStatus()
        );
    }

    private void publishOnlineStatusChangedIfNeeded(
            Shipper shipper,
            ShipperOnlineStatus previousStatus
    ) {
        if (previousStatus == shipper.getOnlineStatus()) {
            return;
        }

        eventPublisher.publishEvent(
                new ShipperOnlineStatusChangedEvent(
                        shipper.getId(),
                        shipper.getOnlineStatus()
                )
        );
    }

    private void recordAvailabilityTransitionIfNeeded(
            Shipper shipper,
            ShipperOnlineStatus previousStatus,
            Instant occurredAt,
            ShipperAvailabilitySessionEndReason endReason
    ) {
        ShipperOnlineStatus currentStatus = shipper.getOnlineStatus();

        if (previousStatus == currentStatus) {
            return;
        }

        availabilitySessionService.recordTransition(
                shipper.getId(),
                previousStatus,
                currentStatus,
                occurredAt,
                endReason
        );
    }
}
