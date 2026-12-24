package com.project.delivery.customer.internal.service;

import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.internal.constant.CustomerRegistrationErrorCode;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.model.CreatedCustomerAccount;
import com.project.delivery.customer.internal.model.CustomerPendingRegistration;
import com.project.delivery.customer.internal.model.CustomerRegistrationData;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class CustomerRegistrationAccountTransactionalService {

    private final CustomerRepository customerRepository;

    @Transactional
    public CreatedCustomerAccount createAccount(
            CustomerPendingRegistration pending,
            String keycloakUserId
    ) {
        CustomerRegistrationData registrationData = pending.registrationData();

        rejectIfCustomerExists(
                pending.normalizedEmail(),
                registrationData.phoneNumber(),
                registrationData.username()
        );

        Customer customer = Customer.builder()
                .email(pending.normalizedEmail())
                .phoneNumber(registrationData.phoneNumber())
                .username(registrationData.username())
                .keycloakUserId(keycloakUserId)
                .build();

        customer = customerRepository.saveAndFlush(customer);

        return new CreatedCustomerAccount(
                customer.getId(),
                customer.getAccountStatus()
        );
    }

    public void rejectIfCustomerExists(
            String email,
            String phoneNumber,
            String username
    ) {
        if (customerRepository.existsByEmail(email)) {
            throw new BusinessException(
                    CustomerRegistrationErrorCode.EMAIL_EXISTS
            );
        }

        if (customerRepository.existsByPhoneNumber(phoneNumber)) {
            throw new BusinessException(
                    CustomerRegistrationErrorCode.PHONE_NUMBER_EXISTS
            );
        }

        if (customerRepository.existsByUsername(username)) {
            throw new BusinessException(
                    CustomerRegistrationErrorCode.USERNAME_EXISTS
            );
        }
    }

    public boolean existsByKeycloakUserId(String keycloakUserId) {
        return customerRepository.existsByKeycloakUserId(keycloakUserId);
    }
}
