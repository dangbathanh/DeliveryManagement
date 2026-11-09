package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.api.service.CustomerAccountStateQueryService;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CustomerAccountStateQueryServiceImpl
        implements CustomerAccountStateQueryService {

    private final CustomerRepository customerRepository;

    @Override
    @Transactional
    public boolean isActive(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero"
            );
        }

        Customer customer = customerRepository
                .findByIdForUpdate(customerId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.CUSTOMER_NOT_FOUND
                ));

        customer.restoreExpiredSuspension(Instant.now());

        return customer.getAccountStatus()
                == AccountStatus.ACTIVE;
    }
}
