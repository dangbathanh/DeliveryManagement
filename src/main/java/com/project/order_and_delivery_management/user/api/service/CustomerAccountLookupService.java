package com.project.order_and_delivery_management.user.api.service;

import java.util.Optional;

public interface CustomerAccountLookupService {

    Optional<Long> findCustomerIdByPhoneNumber(String phoneNumber);
}