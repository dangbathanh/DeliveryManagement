package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.model.AccountSearchCriteria;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.customer.api.dto.response.CustomerAccountSummaryResponse;
import com.project.delivery.customer.api.service.CustomerAccountSearchService;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.mapper.CustomerAccountSummaryMapper;
import com.project.delivery.customer.internal.repository.CustomerAccountSpecifications;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerAccountSearchServiceImpl implements CustomerAccountSearchService {

    private final CustomerRepository customerRepository;
    private final CustomerAccountSummaryMapper accountSummaryMapper;

    @Override
    @Transactional(readOnly = true)
    public PagedData<CustomerAccountSummaryResponse> search(
            String keyword,
            AccountStatus status,
            int page,
            int size
    ) {
        AccountSearchCriteria criteria = AccountSearchCriteria.of(keyword, page, size);

        Page<Customer> customers = customerRepository.findAll(
                CustomerAccountSpecifications.from(criteria, status),
                criteria.pageRequest()
        );

        return PagedData.<CustomerAccountSummaryResponse>builder()
                .page(customers.getNumber())
                .size(customers.getSize())
                .totalElements(customers.getTotalElements())
                .totalPages(customers.getTotalPages())
                .content(customers.getContent().stream().map(accountSummaryMapper::toSummary).toList())
                .build();
    }
}
