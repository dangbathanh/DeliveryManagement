package com.project.delivery.customer.api.service;

import java.util.Optional;

public interface CustomerAccountLookupService {

    Optional<Long> findCustomerIdByPhoneNumber(String phoneNumber);
}
