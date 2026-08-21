package com.project.order_and_delivery_management.user.internal.mapper;

import com.project.order_and_delivery_management.user.api.dto.response.CustomerProfileResponse;
import com.project.order_and_delivery_management.user.internal.entity.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface CustomerProfileMapper {

    CustomerProfileResponse toResponse(Customer customer);
}