package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.api.dto.request.CreateCustomerAddressRequest;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.entity.CustomerAddress;
import com.project.delivery.customer.internal.mapper.CustomerAddressMapper;
import com.project.delivery.customer.internal.repository.CustomerAddressRepository;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerAddressServiceImplTest {
    private static final long CUSTOMER_ID = 1L;
    private static final long ADDRESS_ID = 2L;
    private static final CreateCustomerAddressRequest REQUEST = new CreateCustomerAddressRequest(
            "Customer", "0900000000", "Street", "City", BigDecimal.ONE, BigDecimal.TEN, false);
    @Mock private CustomerRepository customers;
    @Mock private CustomerAddressRepository addresses;
    @Mock private CustomerAddressMapper mapper;
    @InjectMocks private CustomerAddressServiceImpl service;

    @Test
    void firstAddressIsDefaultEvenWhenNotRequested() {
        Customer customer = Customer.builder().build();
        when(customers.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(customer));
        when(addresses.save(any(CustomerAddress.class))).thenAnswer(call -> call.getArgument(0));

        service.createAddress(CUSTOMER_ID, REQUEST);

        var saved = ArgumentCaptor.forClass(CustomerAddress.class);
        verify(addresses).save(saved.capture());
        assertTrue(saved.getValue().isDefault());
        assertSame(customer, saved.getValue().getCustomer());
    }

    @Test
    void laterAddressIsNotDefaultWhenFlagIsMissing() {
        when(customers.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(Customer.builder().build()));
        when(addresses.countByCustomerId(CUSTOMER_ID)).thenReturn(1L);
        when(addresses.save(any(CustomerAddress.class))).thenAnswer(call -> call.getArgument(0));

        service.createAddress(CUSTOMER_ID, new CreateCustomerAddressRequest(
                "Customer", "0900000000", "Street", "City", BigDecimal.ONE, BigDecimal.TEN, null));

        var saved = ArgumentCaptor.forClass(CustomerAddress.class);
        verify(addresses).save(saved.capture());
        assertFalse(saved.getValue().isDefault());
    }

    @Test
    void rejectsCreationAtAddressLimit() {
        when(customers.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(Customer.builder().build()));
        when(addresses.countByCustomerId(CUSTOMER_ID)).thenReturn((long) BaseConstant.CUSTOMER_ADDRESS_MAX_COUNT);

        var error = assertThrows(BusinessException.class, () -> service.createAddress(CUSTOMER_ID, REQUEST));

        assertEquals(ErrorCode.CUSTOMER_ADDRESS_LIMIT_REACHED, error.getCode());
        verify(addresses, never()).save(any());
    }

    @Test
    void updateRequiresAnAddressOwnedByTheCustomer() {
        when(addresses.findByIdAndCustomerId(ADDRESS_ID, CUSTOMER_ID)).thenReturn(Optional.empty());

        var error = assertThrows(BusinessException.class, () -> service.updateAddress(CUSTOMER_ID, ADDRESS_ID, null));

        assertEquals(ErrorCode.ADDRESS_NOT_FOUND, error.getCode());
    }

    @Test
    void deletingDefaultPromotesOldestRemainingAddress() {
        CustomerAddress current = CustomerAddress.builder().isDefault(true).build();
        CustomerAddress oldest = CustomerAddress.builder().build();
        when(customers.findByIdForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(Customer.builder().build()));
        when(addresses.findByIdAndCustomerIdForUpdate(ADDRESS_ID, CUSTOMER_ID)).thenReturn(Optional.of(current));
        when(addresses.findAllByCustomerIdAndIsDefaultTrue(CUSTOMER_ID)).thenReturn(List.of(current));
        when(addresses.findFirstByCustomerIdAndIdNotOrderByCreatedAtAsc(CUSTOMER_ID, ADDRESS_ID))
                .thenReturn(Optional.of(oldest));

        service.deleteAddress(CUSTOMER_ID, ADDRESS_ID);

        assertTrue(oldest.isDefault());
        assertFalse(current.isDefault());
        verify(addresses).delete(current);
    }
}
