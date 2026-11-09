package com.project.delivery.admin.internal.mapper;

import com.project.delivery.admin.api.dto.response.AdminAccountRestrictionResponse;
import com.project.delivery.customer.api.model.CustomerRestrictionResult;
import com.project.delivery.shipper.api.model.ShipperRestrictionResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface AdminAccountRestrictionMapper {

    @Mapping(target = "accountId", source = "shipperId")
    @Mapping(target = "accountType", constant = "SHIPPER")
    @Mapping(target = "accountStatus", source = "accessStatus")
    AdminAccountRestrictionResponse toResponse(ShipperRestrictionResult result);

    @Mapping(target = "accountId", source = "customerId")
    @Mapping(target = "accountType", constant = "CUSTOMER")
    AdminAccountRestrictionResponse toResponse(CustomerRestrictionResult result);
}
