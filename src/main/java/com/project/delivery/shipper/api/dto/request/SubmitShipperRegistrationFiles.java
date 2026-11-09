package com.project.delivery.shipper.api.dto.request;

import org.springframework.web.multipart.MultipartFile;

public record SubmitShipperRegistrationFiles(
        MultipartFile identityImageFront,
        MultipartFile identityImageBack,
        MultipartFile driverLicenseFront,
        MultipartFile vehicleRegistration
) {
}