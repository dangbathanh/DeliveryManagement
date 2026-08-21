package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.user.api.dto.request.UpdateCustomerProfileRequest;
import com.project.order_and_delivery_management.user.api.dto.response.CustomerProfileResponse;

public interface CustomerProfileService {

    CustomerProfileResponse getProfile(Long customerId);

    CustomerProfileResponse updateProfile(Long customerId, UpdateCustomerProfileRequest request);
}