package com.project.delivery.customer.internal.mapper;

import com.project.delivery.customer.api.model.CustomerRestrictionResult;
import com.project.delivery.customer.internal.entity.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface CustomerRestrictionMapper {

    @Mapping(target = "customerId", source = "id")
    CustomerRestrictionResult toResult(Customer customer);
}
