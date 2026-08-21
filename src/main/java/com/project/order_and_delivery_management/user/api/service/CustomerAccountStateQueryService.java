package com.project.order_and_delivery_management.user.api.service;

public interface CustomerAccountStateQueryService {

    boolean isActive(Long customerId);
}