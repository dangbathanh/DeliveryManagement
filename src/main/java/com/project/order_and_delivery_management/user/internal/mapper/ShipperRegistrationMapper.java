package com.project.order_and_delivery_management.user.internal.mapper;

import com.project.order_and_delivery_management.user.api.dto.response.ShipperRegistrationDetailResponse;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRegistrationReviewResponse;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRegistrationSummaryResponse;
import com.project.order_and_delivery_management.user.internal.entity.ShipperRegistration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ShipperRegistrationMapper {

    @Mapping(target = "registrationId", source = "id")
    @Mapping(target = "shipperId", source = "shipper.id")
    @Mapping(target = "phoneNumber", source = "shipper.phoneNumber")
    @Mapping(target = "submittedAt", source = "createdAt")
    ShipperRegistrationSummaryResponse toSummaryResponse(
            ShipperRegistration registration
    );

    @Mapping(target = "registrationId", source = "registration.id")
    @Mapping(target = "shipperId", source = "registration.shipper.id")
    @Mapping(target = "fullName", source = "registration.fullName")
    @Mapping(target = "phoneNumber", source = "registration.shipper.phoneNumber")
    @Mapping(target = "email", source = "registration.shipper.email")
    @Mapping(target = "vehicleType", source = "registration.vehicleType")
    @Mapping(target = "licensePlate", source = "registration.licensePlate")
    @Mapping(
            target = "driverLicenseNumber",
            source = "registration.driverLicenseNumber"
    )
    @Mapping(target = "status", source = "registration.status")
    @Mapping(
            target = "accountStatus",
            source = "registration.shipper.accountStatus"
    )
    @Mapping(
            target = "rejectionReason",
            source = "registration.rejectionReason"
    )
    @Mapping(target = "submittedAt", source = "registration.createdAt")
    @Mapping(
            target = "identityImageFrontUrl",
            source = "identityImageFrontUrl"
    )
    @Mapping(
            target = "identityImageBackUrl",
            source = "identityImageBackUrl"
    )
    @Mapping(
            target = "driverLicenseFrontUrl",
            source = "driverLicenseFrontUrl"
    )
    @Mapping(
            target = "vehicleRegistrationUrl",
            source = "vehicleRegistrationUrl"
    )
    ShipperRegistrationDetailResponse toDetailResponse(
            ShipperRegistration registration,
            String identityImageFrontUrl,
            String identityImageBackUrl,
            String driverLicenseFrontUrl,
            String vehicleRegistrationUrl
    );
    @Mapping(target = "registrationId", source = "id")
    @Mapping(target = "registrationStatus", source = "status")
    @Mapping(target = "accountStatus", source = "shipper.accountStatus")
    @Mapping(target = "rejectionReason", source = "rejectionReason")
    @Mapping(target = "reviewedAt", source = "updatedAt")
    ShipperRegistrationReviewResponse toReviewResponse(
            ShipperRegistration registration
    );

}