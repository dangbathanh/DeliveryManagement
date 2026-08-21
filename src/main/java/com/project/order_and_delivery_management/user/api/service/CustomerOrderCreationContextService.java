package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.user.api.dto.response.CustomerOrderCreationContext;

public interface CustomerOrderCreationContextService {

    CustomerOrderCreationContext getCreationContext(
            Long customerId,
            Long pickupAddressId
    );
}