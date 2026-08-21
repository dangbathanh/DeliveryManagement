package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.user.api.dto.request.UpdateCustomerProfileRequest;
import com.project.order_and_delivery_management.user.api.dto.response.CustomerProfileResponse;
import com.project.order_and_delivery_management.user.api.service.CustomerProfileService;
import com.project.order_and_delivery_management.user.internal.entity.Customer;
import com.project.order_and_delivery_management.user.internal.mapper.CustomerProfileMapper;
import com.project.order_and_delivery_management.user.internal.repository.CustomerRepository;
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
    @Transactional(readOnly = true)
    public CustomerProfileResponse getProfile(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.CUSTOMER_NOT_FOUND));

        return customerProfileMapper.toResponse(customer);
    }

    @Override
    @Transactional
    public CustomerProfileResponse updateProfile(Long customerId, UpdateCustomerProfileRequest request) {
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.CUSTOMER_NOT_FOUND));

        String username = request.username().trim();

        if (!username.equals(customer.getUsername())
                && customerRepository.existsByUsernameAndIdNot(username, customerId)) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.USER_USERNAME_EXISTS);
        }

        customer.updateProfile(username, request.dateOfBirth());
        customerRepository.saveAndFlush(customer);

        log.info("Customer profile updated. customerId={}", customerId);

        return customerProfileMapper.toResponse(customer);
    }
}