package com.project.delivery.customer.internal.mapper;

import com.project.delivery.customer.api.dto.response.CustomerProfileResponse;
import com.project.delivery.customer.internal.entity.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface CustomerProfileMapper {

    CustomerProfileResponse toResponse(Customer customer);
}
