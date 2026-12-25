package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.customer.api.dto.response.CustomerAccountSummaryResponse;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.mapper.CustomerAccountSummaryMapper;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomerAccountSearchServiceImplTest {

    private final CustomerRepository customerRepository = mock();
    private final CustomerAccountSearchServiceImpl service = new CustomerAccountSearchServiceImpl(
            customerRepository, Mappers.getMapper(CustomerAccountSummaryMapper.class));

    @Test
    void search_returnsPagedAccountSummaries() {
        Customer customer = Customer.builder()
                .username("an")
                .phoneNumber("0900000001")
                .email("an@example.test")
                .build();
        customer.setId(7L);
        PageRequest pageRequest = PageRequest.of(1, 1, Sort.by(Sort.Order.desc("id")));
        when(customerRepository.findAll(ArgumentMatchers.<Specification<Customer>>any(), eq(pageRequest)))
                .thenReturn(new PageImpl<>(List.of(customer), pageRequest, 3));

        PagedData<CustomerAccountSummaryResponse> result = service.search("an", AccountStatus.ACTIVE, 1, 1);

        assertEquals(3, result.getTotalElements());
        assertEquals(
                List.of(new CustomerAccountSummaryResponse(
                        7L, "an", "0900000001", "an@example.test", AccountStatus.ACTIVE, null, null, null)),
                result.getContent()
        );
    }
}
