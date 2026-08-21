package com.project.order_and_delivery_management.user.internal.mapper;

import com.project.order_and_delivery_management.user.api.dto.response.AccountRestrictionResponse;
import com.project.order_and_delivery_management.user.internal.entity.Customer;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface AccountRestrictionMapper {

    @Mapping(target = "accountId", source = "id")
    @Mapping(target = "domain", constant = "CUSTOMER")
    AccountRestrictionResponse toResponse(Customer customer);

    @Mapping(target = "accountId", source = "id")
    @Mapping(target = "domain", constant = "SHIPPER")
    AccountRestrictionResponse toResponse(Shipper shipper);
}