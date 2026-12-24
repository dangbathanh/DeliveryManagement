package com.project.delivery.customer.internal.service;

import com.project.delivery.customer.internal.event.CustomerAccessChangedEvent;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CustomerSuspensionExpiryTransactionalService {

    private final CustomerRepository customerRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public boolean restoreIfExpired(Long customerId, Instant now) {
        boolean restored = customerRepository.findByIdForUpdate(customerId)
                .map(customer -> customer.restoreExpiredSuspension(now))
                .orElse(false);

        if (restored) {
            eventPublisher.publishEvent(new CustomerAccessChangedEvent(customerId));
        }

        return restored;
    }
}
