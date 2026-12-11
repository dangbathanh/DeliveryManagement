package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.util.AccountInputNormalizer;
import com.project.delivery.customer.api.dto.request.UpdateCustomerProfileRequest;
import com.project.delivery.customer.api.dto.response.CustomerProfileResponse;
import com.project.delivery.customer.api.service.CustomerProfileService;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.mapper.CustomerProfileMapper;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerProfileServiceImpl implements CustomerProfileService {

    private final CustomerRepository customerRepository;
    private final CustomerProfileMapper customerProfileMapper;

    @Override
    public CustomerProfileResponse getProfile(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.CUSTOMER_NOT_FOUND));

        return customerProfileMapper.toResponse(customer);
    }

    @Override
    @Transactional
    public CustomerProfileResponse updateProfile(
            Long customerId,
            UpdateCustomerProfileRequest request
    ) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.CUSTOMER_NOT_FOUND
                ));

        String username = AccountInputNormalizer.username(request.username());

        if (!username.equals(customer.getUsername())
                && customerRepository.existsByUsernameAndIdNot(username, customerId)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.USER_USERNAME_EXISTS
            );
        }

        customer.updateProfile(username, request.dateOfBirth());

        log.info("Customer profile updated. customerId={}", customerId);

        return customerProfileMapper.toResponse(customer);
    }

}
