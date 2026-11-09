package com.project.delivery.customer.internal.service;

import com.project.delivery.auth.api.model.AccountTokenData;
import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CustomerLoginAccountStateService {

    private final CustomerRepository customerRepository;

    @Transactional
    public AccountTokenData loadEligibleAccount(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(this::badCredentials);

        customer.restoreExpiredSuspension(Instant.now());

        AccountStatus accountStatus = customer.getAccountStatus();

        if (accountStatus == AccountStatus.SUSPENDED) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        if (accountStatus == AccountStatus.BANNED) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_BANNED
            );
        }

        if (accountStatus != AccountStatus.ACTIVE) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_INACTIVE
            );
        }

        return new AccountTokenData(customer.getId(), Set.of());
    }

    private BusinessException badCredentials() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.BAD_CREDENTIALS
        );
    }
}
