package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.user.api.dto.response.CustomerOrderCreationContext;
import com.project.order_and_delivery_management.user.api.service.CustomerOrderCreationContextService;
import com.project.order_and_delivery_management.user.internal.entity.Customer;
import com.project.order_and_delivery_management.user.internal.entity.CustomerAddress;
import com.project.order_and_delivery_management.user.internal.repository.CustomerAddressRepository;
import com.project.order_and_delivery_management.user.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CustomerOrderCreationContextServiceImpl
        implements CustomerOrderCreationContextService {

    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository customerAddressRepository;

    @Override
    @Transactional
    public CustomerOrderCreationContext getCreationContext(
            Long customerId,
            Long pickupAddressId
    ) {
        validateIds(customerId, pickupAddressId);

        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.CUSTOMER_NOT_FOUND
                ));

        customer.restoreExpiredSuspension(Instant.now());
        ensureCustomerCanCreateOrder(customer);

        CustomerAddress address = customerAddressRepository
                .findByIdAndCustomerIdForOrderSnapshot(
                        pickupAddressId,
                        customerId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ADDRESS_NOT_FOUND
                ));

        String senderName = StringUtils.hasText(address.getContactName())
                ? address.getContactName().trim()
                : customer.getUsername().trim();

        return new CustomerOrderCreationContext(
                customer.getId(),
                senderName,
                address.getContactPhone().trim(),
                address.getDetailAddress().trim(),
                address.getMapAddress().trim(),
                address.getProvinceCode(),
                address.getLatitude(),
                address.getLongitude()
        );
    }

    private void ensureCustomerCanCreateOrder(Customer customer) {
        AccountStatus status = customer.getAccountStatus();

        if (status == AccountStatus.ACTIVE) {
            return;
        }

        if (status == AccountStatus.SUSPENDED) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        if (status == AccountStatus.BANNED) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCOUNT_BANNED
            );
        }

        throw new BusinessException(
                HttpStatus.FORBIDDEN,
                ErrorCode.ACCOUNT_INACTIVE
        );
    }

    private void validateIds(Long customerId, Long pickupAddressId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero"
            );
        }

        if (pickupAddressId == null || pickupAddressId <= 0) {
            throw new IllegalArgumentException(
                    "Pickup address ID must be greater than zero"
            );
        }
    }
}