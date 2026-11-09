package com.project.delivery.customer.api.service;

import com.project.delivery.customer.api.dto.response.CustomerOrderCreationContext;

public interface CustomerOrderCreationContextService {

    CustomerOrderCreationContext getCreationContext(
            Long customerId,
            Long pickupAddressId
    );
}
