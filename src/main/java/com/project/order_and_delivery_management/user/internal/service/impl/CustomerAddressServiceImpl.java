package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.user.api.dto.request.CreateCustomerAddressRequest;
import com.project.order_and_delivery_management.user.api.dto.request.UpdateCustomerAddressRequest;
import com.project.order_and_delivery_management.user.api.dto.response.CustomerAddressResponse;
import com.project.order_and_delivery_management.user.api.service.CustomerAddressService;
import com.project.order_and_delivery_management.user.internal.entity.Customer;
import com.project.order_and_delivery_management.user.internal.entity.CustomerAddress;
import com.project.order_and_delivery_management.user.internal.mapper.CustomerAddressMapper;
import com.project.order_and_delivery_management.user.internal.repository.CustomerAddressRepository;
import com.project.order_and_delivery_management.user.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerAddressServiceImpl implements CustomerAddressService {

    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final CustomerAddressMapper customerAddressMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CustomerAddressResponse> getAddresses(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw customerNotFound();
        }

        List<CustomerAddress> addresses =
                customerAddressRepository.findAllByCustomerId(customerId);

        return customerAddressMapper.toResponses(addresses);
    }


    @Override
    @Transactional
    public CustomerAddressResponse createAddress(Long customerId, CreateCustomerAddressRequest request) {
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(this::customerNotFound);

        long addressCount = customerAddressRepository.countByCustomerId(customerId);

        if (addressCount >= BaseConstant.CUSTOMER_ADDRESS_MAX_COUNT) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.CUSTOMER_ADDRESS_LIMIT_REACHED,
                    BaseConstant.CUSTOMER_ADDRESS_MAX_COUNT
            );
        }

        boolean makeDefault = addressCount == 0 || request.setAsDefault();

        if (makeDefault) {
            clearDefaultAddresses(customerId);
        }

        CustomerAddress address = CustomerAddress.builder()
                .customer(customer)
                .contactName(normalizeNullable(request.contactName()))
                .contactPhone(request.contactPhone().trim())
                .detailAddress(request.detailAddress().trim())
                .mapAddress(request.mapAddress().trim())
                .provinceCode(request.provinceCode().trim())
                .latitude(request.latitude())
                .longitude(request.longitude())
                .isDefault(makeDefault)
                .build();

        address = customerAddressRepository.saveAndFlush(address);

        log.info(
                "Customer address created. customerId={}, addressId={}, isDefault={}",
                customerId,
                address.getId(),
                address.isDefault()
        );

        return customerAddressMapper.toResponse(address);
    }

    @Override
    @Transactional
    public CustomerAddressResponse updateAddress(
            Long customerId,
            Long addressId,
            UpdateCustomerAddressRequest request
    ) {
        CustomerAddress address = customerAddressRepository
                .findByIdAndCustomerIdForUpdate(addressId, customerId)
                .orElseThrow(this::addressNotFound);

        address.updateDetails(
                normalizeNullable(request.contactName()),
                request.contactPhone().trim(),
                request.detailAddress().trim(),
                request.mapAddress().trim(),
                request.provinceCode().trim(),
                request.latitude(),
                request.longitude()
        );

        address = customerAddressRepository.saveAndFlush(address);

        log.info("Customer address updated. customerId={}, addressId={}", customerId, addressId);

        return customerAddressMapper.toResponse(address);
    }

    @Override
    @Transactional
    public CustomerAddressResponse setDefaultAddress(Long customerId, Long addressId) {
        customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(this::customerNotFound);

        CustomerAddress targetAddress = customerAddressRepository
                .findByIdAndCustomerIdForUpdate(addressId, customerId)
                .orElseThrow(this::addressNotFound);

        clearDefaultAddresses(customerId);
        targetAddress.markDefault();

        targetAddress = customerAddressRepository.saveAndFlush(targetAddress);

        log.info("Customer default address changed. customerId={}, addressId={}", customerId, addressId);

        return customerAddressMapper.toResponse(targetAddress);
    }

    @Override
    @Transactional
    public void deleteAddress(Long customerId, Long addressId) {
        customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(this::customerNotFound);

        CustomerAddress address = customerAddressRepository
                .findByIdAndCustomerIdForUpdate(addressId, customerId)
                .orElseThrow(this::addressNotFound);

        boolean wasDefault = address.isDefault();

        if (wasDefault) {
            clearDefaultAddresses(customerId);

            Optional<CustomerAddress> replacement = customerAddressRepository
                    .findFirstByCustomerIdAndIdNotOrderByCreatedAtAsc(customerId, addressId);

            replacement.ifPresent(CustomerAddress::markDefault);
        }

        customerAddressRepository.delete(address);
        customerAddressRepository.flush();

        log.info(
                "Customer address deleted. customerId={}, addressId={}, wasDefault={}",
                customerId,
                addressId,
                wasDefault
        );
    }

    private void clearDefaultAddresses(Long customerId) {
        List<CustomerAddress> defaultAddresses =
                customerAddressRepository.findAllByCustomerIdAndIsDefaultTrue(customerId);

        defaultAddresses.forEach(CustomerAddress::unmarkDefault);
    }

    private String normalizeNullable(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private BusinessException customerNotFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.CUSTOMER_NOT_FOUND);
    }

    private BusinessException addressNotFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, ErrorCode.ADDRESS_NOT_FOUND);
    }
}
