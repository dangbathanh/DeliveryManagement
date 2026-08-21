package com.project.order_and_delivery_management.user.api.service;

import com.project.order_and_delivery_management.user.api.dto.request.CreateCustomerAddressRequest;
import com.project.order_and_delivery_management.user.api.dto.request.UpdateCustomerAddressRequest;
import com.project.order_and_delivery_management.user.api.dto.response.CustomerAddressResponse;

import java.util.List;

public interface CustomerAddressService {

    List<CustomerAddressResponse> getAddresses(Long customerId);

    CustomerAddressResponse createAddress(Long customerId, CreateCustomerAddressRequest request);

    CustomerAddressResponse updateAddress(Long customerId, Long addressId, UpdateCustomerAddressRequest request);

    CustomerAddressResponse setDefaultAddress(Long customerId, Long addressId);

    void deleteAddress(Long customerId, Long addressId);
}