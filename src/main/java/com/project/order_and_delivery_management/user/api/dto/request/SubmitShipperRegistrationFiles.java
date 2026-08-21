package com.project.order_and_delivery_management.user.api.dto.request;

import org.springframework.web.multipart.MultipartFile;

public record SubmitShipperRegistrationFiles(
        MultipartFile identityImageFront,
        MultipartFile identityImageBack,
        MultipartFile driverLicenseFront,
        MultipartFile vehicleRegistration
) {
}