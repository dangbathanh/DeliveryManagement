package com.project.delivery.customer.internal.mapper;

import com.project.delivery.customer.api.dto.response.CustomerAccountSummaryResponse;
import com.project.delivery.customer.internal.entity.Customer;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CustomerAccountSummaryMapper {

    CustomerAccountSummaryResponse toSummary(Customer customer);
}
