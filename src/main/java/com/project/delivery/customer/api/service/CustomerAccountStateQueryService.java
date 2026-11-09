package com.project.delivery.customer.api.service;

public interface CustomerAccountStateQueryService {

    boolean isActive(Long customerId);
}
