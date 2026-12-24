package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.customer.api.model.BanCustomerCommand;
import com.project.delivery.customer.api.model.CustomerRestrictionResult;
import com.project.delivery.customer.api.model.RestoreCustomerCommand;
import com.project.delivery.customer.api.model.SuspendCustomerCommand;
import com.project.delivery.customer.api.service.CustomerRestrictionService;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.event.CustomerAccessChangedEvent;
import com.project.delivery.customer.internal.mapper.CustomerRestrictionMapper;
import com.project.delivery.customer.internal.repository.CustomerRepository;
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
public class CustomerRestrictionServiceImpl implements CustomerRestrictionService {

    private final CustomerRepository customerRepository;
    private final CustomerRestrictionMapper customerRestrictionMapper;
    private final AccessTokenRevocationService accessTokenRevocationService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public CustomerRestrictionResult suspend(SuspendCustomerCommand command) {
        Instant now = Instant.now();

        if (!command.suspendedUntil().isAfter(now)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.ACCOUNT_SUSPENSION_UNTIL_INVALID
            );
        }

        Customer customer = loadCustomerForUpdate(command.customerId());
        customer.restoreExpiredSuspension(now);

        if (!customer.suspend(
                command.suspendedUntil(),
                command.reason().trim(),
                command.adminId(),
                now
        )) {
            throw invalidTransition(customer);
        }

        customerRepository.saveAndFlush(customer);
        revokeAccessTokens(customer.getId(), now);
        publishAccessChanged(customer.getId());

        log.info(
                "Customer suspended. customerId={}, adminId={}, suspendedUntil={}",
                customer.getId(),
                command.adminId(),
                customer.getSuspendedUntil()
        );

        return customerRestrictionMapper.toResult(customer);
    }

    @Override
    @Transactional
    public CustomerRestrictionResult ban(BanCustomerCommand command) {
        Instant now = Instant.now();
        Customer customer = loadCustomerForUpdate(command.customerId());

        customer.restoreExpiredSuspension(now);

        if (!customer.ban(
                command.reason().trim(),
                command.adminId(),
                now
        )) {
            throw invalidTransition(customer);
        }

        customerRepository.saveAndFlush(customer);
        revokeAccessTokens(customer.getId(), now);
        publishAccessChanged(customer.getId());

        log.info(
                "Customer banned. customerId={}, adminId={}",
                customer.getId(),
                command.adminId()
        );

        return customerRestrictionMapper.toResult(customer);
    }

    @Override
    @Transactional
    public CustomerRestrictionResult restore(RestoreCustomerCommand command) {
        Instant now = Instant.now();
        Customer customer = loadCustomerForUpdate(command.customerId());

        boolean expiredSuspensionRestored =
                customer.restoreExpiredSuspension(now);

        if (!expiredSuspensionRestored && !customer.restore()) {
            throw invalidTransition(customer);
        }

        customerRepository.saveAndFlush(customer);
        publishAccessChanged(customer.getId());

        log.info(
                "Customer restriction restored. customerId={}, adminId={}",
                customer.getId(),
                command.adminId()
        );

        return customerRestrictionMapper.toResult(customer);
    }

    private Customer loadCustomerForUpdate(Long customerId) {
        return customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.CUSTOMER_NOT_FOUND
                ));
    }

    private void revokeAccessTokens(Long customerId, Instant revokedAt) {
        accessTokenRevocationService.revokeIssuedBefore(
                AccountType.CUSTOMER,
                customerId,
                revokedAt
        );
    }

    private void publishAccessChanged(Long customerId) {
        eventPublisher.publishEvent(new CustomerAccessChangedEvent(customerId));
    }

    private BusinessException invalidTransition(Customer customer) {
        return new BusinessException(
                HttpStatus.CONFLICT,
                ErrorCode.ACCOUNT_STATUS_TRANSITION_INVALID,
                customer.getAccountStatus()
        );
    }
}
