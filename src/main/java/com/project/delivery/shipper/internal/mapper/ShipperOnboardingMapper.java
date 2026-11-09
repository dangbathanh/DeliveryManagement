package com.project.delivery.shipper.internal.mapper;

import com.project.delivery.shipper.api.dto.response.ShipperOnboardingStatusResponse;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.internal.entity.ShipperRegistration;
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
    @Mapping(target = "accessStatus", source = "accessStatus")
    @Mapping(target = "onboardingStatus", source = "onboardingStatus")
    @Mapping(target = "submittedAt", source = "registration.createdAt")
    ShipperOnboardingStatusResponse toResponse(
            ShipperRegistration registration,
            ShipperAccessStatus accessStatus,
            ShipperOnboardingStatus onboardingStatus
    );
}
