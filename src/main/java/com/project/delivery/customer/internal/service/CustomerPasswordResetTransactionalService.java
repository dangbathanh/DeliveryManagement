package com.project.delivery.customer.internal.service;

import com.project.delivery.core.util.Sha256TokenHasher;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.model.CustomerPasswordResetAuthorization;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CustomerPasswordResetTransactionalService {

    private final CustomerRepository customerRepository;
    private final Sha256TokenHasher tokenHasher;

    @Transactional
    public boolean updatePasswordIfAuthorizationIsValid(
            CustomerPasswordResetAuthorization authorization,
            String encodedPassword
    ) {
        if (authorization.state()
                != CustomerPasswordResetAuthorization.State.PROCESSING) {
            throw new IllegalArgumentException(
                    "Processing password reset authorization is required"
            );
        }

        Customer customer = customerRepository.findByIdForUpdate(
                        authorization.customerId()
                )
                .orElse(null);

        if (customer == null
                || !Objects.equals(
                        customer.getEmail(),
                        authorization.email()
                )) {
            return false;
        }

        String currentPasswordHashFingerprint = tokenHasher.hash(
                customer.getPassword()
        );

        if (!Objects.equals(
                currentPasswordHashFingerprint,
                authorization.passwordHashFingerprint()
        )) {
            return false;
        }

        customer.changePassword(encodedPassword);
        customerRepository.saveAndFlush(customer);
        return true;
    }
}
