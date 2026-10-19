package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.ShipperAvailabilitySessionEndReason;
import com.project.order_and_delivery_management.core.constant.ShipperOnlineStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.user.api.dto.request.BanAccountRequest;
import com.project.order_and_delivery_management.user.api.dto.request.SuspendAccountRequest;
import com.project.order_and_delivery_management.user.api.dto.response.AccountRestrictionResponse;
import com.project.order_and_delivery_management.user.api.event.ShipperOnlineStatusChangedEvent;
import com.project.order_and_delivery_management.user.api.service.AccountRestrictionService;
import com.project.order_and_delivery_management.user.api.service.AuthTokenService;
import com.project.order_and_delivery_management.user.internal.entity.Customer;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.mapper.AccountRestrictionMapper;
import com.project.order_and_delivery_management.user.internal.repository.CustomerRepository;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
import com.project.order_and_delivery_management.user.internal.service.ShipperAvailabilitySessionService;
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
public class AccountRestrictionServiceImpl implements AccountRestrictionService {

    private final CustomerRepository customerRepository;
    private final ShipperRepository shipperRepository;
    private final AccountRestrictionMapper accountRestrictionMapper;
    private final AuthTokenService authTokenService;
    private final ApplicationEventPublisher eventPublisher;
    private final ShipperAvailabilitySessionService availabilitySessionService;

    @Override
    @Transactional
    public AccountRestrictionResponse suspend(AuthDomain domain, Long accountId, Long adminId, SuspendAccountRequest request) {
        Instant now = Instant.now();

        if (!request.suspendedUntil().isAfter(now)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, ErrorCode.ACCOUNT_SUSPENSION_UNTIL_INVALID);
        }

        return switch (domain) {
            case CUSTOMER -> suspendCustomer(accountId, adminId, request, now);
            case SHIPPER -> suspendShipper(accountId, adminId, request, now);
            case ADMIN -> throw restrictionNotSupported(domain);
        };
    }

    @Override
    @Transactional
    public AccountRestrictionResponse ban(AuthDomain domain, Long accountId, Long adminId, BanAccountRequest request) {
        Instant now = Instant.now();

        return switch (domain) {
            case CUSTOMER -> banCustomer(accountId, adminId, request, now);
            case SHIPPER -> banShipper(accountId, adminId, request, now);
            case ADMIN -> throw restrictionNotSupported(domain);
        };
    }

    @Override
    @Transactional
    public AccountRestrictionResponse restore(AuthDomain domain, Long accountId, Long adminId) {
        Instant now = Instant.now();

        return switch (domain) {
            case CUSTOMER -> restoreCustomer(accountId, adminId, now);
            case SHIPPER -> restoreShipper(accountId, adminId, now);
            case ADMIN -> throw restrictionNotSupported(domain);
        };
    }

    private AccountRestrictionResponse suspendCustomer(Long accountId, Long adminId, SuspendAccountRequest request, Instant now) {
        Customer customer = customerRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.CUSTOMER_NOT_FOUND));

        customer.restoreExpiredSuspension(now);

        if (!customer.suspend(request.suspendedUntil(), request.reason().trim(), adminId, now)) {
            throw invalidTransition(customer.getAccountStatus());
        }

        customerRepository.saveAndFlush(customer);
        authTokenService.revokeAll(AuthDomain.CUSTOMER, customer.getId());

        log.info("Customer suspended. customerId={}, adminId={}, suspendedUntil={}",
                customer.getId(), adminId, customer.getSuspendedUntil());

        return accountRestrictionMapper.toResponse(customer);
    }

    private AccountRestrictionResponse suspendShipper(
            Long accountId,
            Long adminId,
            SuspendAccountRequest request,
            Instant now
    ) {
        Shipper shipper = shipperRepository
                .findByIdForUpdate(accountId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.SHIPPER_NOT_FOUND
                ));

        shipper.restoreExpiredSuspension(now);

        ShipperOnlineStatus previousOnlineStatus =
                shipper.getOnlineStatus();

        if (!shipper.suspend(
                request.suspendedUntil(),
                request.reason().trim(),
                adminId,
                now
        )) {
            throw invalidTransition(
                    shipper.getAccountStatus()
            );
        }

        recordAvailabilityTransitionIfNeeded(
                shipper,
                previousOnlineStatus,
                now,
                ShipperAvailabilitySessionEndReason.ACCOUNT_SUSPENDED
        );

        shipperRepository.saveAndFlush(shipper);
        authTokenService.revokeAll(
                AuthDomain.SHIPPER,
                shipper.getId()
        );

        publishOnlineStatusChangedIfNeeded(
                shipper,
                previousOnlineStatus
        );

        log.info(
                "Shipper suspended. shipperId={}, adminId={}, suspendedUntil={}",
                shipper.getId(),
                adminId,
                shipper.getSuspendedUntil()
        );

        return accountRestrictionMapper.toResponse(shipper);
    }

    private AccountRestrictionResponse banCustomer(Long accountId, Long adminId, BanAccountRequest request, Instant now) {
        Customer customer = customerRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.CUSTOMER_NOT_FOUND));

        customer.restoreExpiredSuspension(now);

        if (!customer.ban(request.reason().trim(), adminId, now)) {
            throw invalidTransition(customer.getAccountStatus());
        }

        customerRepository.saveAndFlush(customer);
        authTokenService.revokeAll(AuthDomain.CUSTOMER, customer.getId());

        log.info("Customer banned. customerId={}, adminId={}", customer.getId(), adminId);

        return accountRestrictionMapper.toResponse(customer);
    }

    private AccountRestrictionResponse banShipper(
            Long accountId,
            Long adminId,
            BanAccountRequest request,
            Instant now
    ) {
        Shipper shipper = shipperRepository
                .findByIdForUpdate(accountId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.SHIPPER_NOT_FOUND
                ));

        shipper.restoreExpiredSuspension(now);

        ShipperOnlineStatus previousOnlineStatus =
                shipper.getOnlineStatus();

        if (!shipper.ban(
                request.reason().trim(),
                adminId,
                now
        )) {
            throw invalidTransition(
                    shipper.getAccountStatus()
            );
        }

        recordAvailabilityTransitionIfNeeded(
                shipper,
                previousOnlineStatus,
                now,
                ShipperAvailabilitySessionEndReason.ACCOUNT_BANNED
        );

        shipperRepository.saveAndFlush(shipper);
        authTokenService.revokeAll(
                AuthDomain.SHIPPER,
                shipper.getId()
        );

        publishOnlineStatusChangedIfNeeded(
                shipper,
                previousOnlineStatus
        );

        log.info(
                "Shipper banned. shipperId={}, adminId={}",
                shipper.getId(),
                adminId
        );

        return accountRestrictionMapper.toResponse(shipper);
    }

    private AccountRestrictionResponse restoreCustomer(Long accountId, Long adminId, Instant now) {
        Customer customer = customerRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.CUSTOMER_NOT_FOUND));

        boolean expiredSuspensionRestored = customer.restoreExpiredSuspension(now);

        if (!expiredSuspensionRestored && !customer.restore()) {
            throw invalidTransition(customer.getAccountStatus());
        }

        customerRepository.saveAndFlush(customer);

        log.info("Customer restriction restored. customerId={}, adminId={}", customer.getId(), adminId);

        return accountRestrictionMapper.toResponse(customer);
    }

    private AccountRestrictionResponse restoreShipper(Long accountId, Long adminId, Instant now) {
        Shipper shipper = shipperRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.SHIPPER_NOT_FOUND));

        boolean expiredSuspensionRestored = shipper.restoreExpiredSuspension(now);

        if (!expiredSuspensionRestored && !shipper.restore()) {
            throw invalidTransition(shipper.getAccountStatus());
        }

        shipperRepository.saveAndFlush(shipper);

        log.info("Shipper restriction restored. shipperId={}, adminId={}", shipper.getId(), adminId);

        return accountRestrictionMapper.toResponse(shipper);
    }

    private BusinessException invalidTransition(Object currentStatus) {
        return new BusinessException(HttpStatus.CONFLICT, ErrorCode.ACCOUNT_STATUS_TRANSITION_INVALID, currentStatus);
    }

    private BusinessException restrictionNotSupported(AuthDomain domain) {
        return new BusinessException(HttpStatus.BAD_REQUEST, ErrorCode.ACCOUNT_RESTRICTION_NOT_SUPPORTED, domain);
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
        ShipperOnlineStatus currentStatus =
                shipper.getOnlineStatus();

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