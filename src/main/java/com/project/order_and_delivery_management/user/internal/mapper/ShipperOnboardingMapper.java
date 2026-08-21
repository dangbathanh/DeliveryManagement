package com.project.order_and_delivery_management.user.internal.mapper;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperOnboardingStatusResponse;
import com.project.order_and_delivery_management.user.internal.entity.ShipperRegistration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ShipperOnboardingMapper {

    @Mapping(target = "registrationId", source = "registration.id")
    @Mapping(target = "registrationStatus", source = "registration.status")
    @Mapping(target = "accountStatus", source = "accountStatus")
    @Mapping(target = "submittedAt", source = "registration.createdAt")
    ShipperOnboardingStatusResponse toResponse(
            ShipperRegistration registration,
            AccountStatus accountStatus
    );
}