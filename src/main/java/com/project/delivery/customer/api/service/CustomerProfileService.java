package com.project.delivery.customer.api.service;

import com.project.delivery.customer.api.dto.request.UpdateCustomerProfileRequest;
import com.project.delivery.customer.api.dto.response.CustomerProfileResponse;

public interface CustomerProfileService {

    CustomerProfileResponse getProfile(Long customerId);

    CustomerProfileResponse updateProfile(Long customerId, UpdateCustomerProfileRequest request);
}
