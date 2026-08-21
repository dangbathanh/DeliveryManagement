package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.user.api.service.CustomerAccountLookupService;
import com.project.order_and_delivery_management.user.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomerAccountLookupServiceImpl
        implements CustomerAccountLookupService {

    private final CustomerRepository customerRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findCustomerIdByPhoneNumber(
            String phoneNumber
    ) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            return Optional.empty();
        }

        return customerRepository
                .findByPhoneNumber(phoneNumber.trim())
                .map(customer -> customer.getId());
    }
}