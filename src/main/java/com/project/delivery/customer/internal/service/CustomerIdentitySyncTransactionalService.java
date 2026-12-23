package com.project.delivery.customer.internal.service;

import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.model.CustomerIdentitySyncState;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomerIdentitySyncTransactionalService {

    private final CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    public Optional<CustomerIdentitySyncState> findPending(Long customerId) {
        return customerRepository.findById(customerId)
                .filter(Customer::isKeycloakSyncPending)
                .map(customer -> new CustomerIdentitySyncState(
                        customer.getId(),
                        customer.getKeycloakUserId(),
                        customer.isLoginAllowed()
                ));
    }

    @Transactional
    public void complete(CustomerIdentitySyncState applied) {
        customerRepository.findByIdForUpdate(applied.customerId())
                .ifPresent(customer -> customer.completeKeycloakSync(
                        applied.loginAllowed()
                ));
    }
}
