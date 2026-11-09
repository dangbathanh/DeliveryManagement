package com.project.delivery.shipper.internal.service;

import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.service.ObjectStorageService;
import com.project.delivery.shipper.api.dto.request.SubmitShipperRegistrationRequest;
import com.project.delivery.shipper.api.dto.response.ShipperOnboardingStatusResponse;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.entity.ShipperRegistration;
import com.project.delivery.shipper.internal.mapper.ShipperOnboardingMapper;
import com.project.delivery.shipper.internal.model.ShipperProfileDocumentType;
import com.project.delivery.shipper.internal.model.ShipperProfileImageKeys;
import com.project.delivery.shipper.internal.repository.ShipperRegistrationRepository;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ShipperOnboardingTransactionalService {

    private final ShipperRepository shipperRepository;
    private final ShipperRegistrationRepository registrationRepository;
    private final ShipperOnboardingMapper onboardingMapper;
    private final ObjectStorageService objectStorageService;

    @Transactional
    public ShipperOnboardingStatusResponse submit(
            Long shipperId,
            SubmitShipperRegistrationRequest request,
            Map<ShipperProfileDocumentType, ShipperProfileImageKeys> images
    ) {
        validateCompleteImageSet(images);

        Shipper shipper = shipperRepository.findByIdForUpdate(shipperId)
                .orElseThrow(this::shipperNotFound);

        if (registrationRepository.existsByShipper_IdAndStatus(
                shipperId,
                ShipperRegistrationStatus.PENDING
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ShipperErrorCode.REGISTRATION_PENDING_EXISTS
            );
        }

        if (!shipper.submitOnboarding()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ShipperErrorCode.ONBOARDING_STATUS_INVALID,
                    shipper.getAccessStatus(),
                    shipper.getOnboardingStatus()
            );
        }

        moveImagesToFinal(images);

        ShipperRegistration registration = ShipperRegistration.builder()
                .shipper(shipper)
                .fullName(request.fullName().trim())
                .vehicleType(request.vehicleType().trim())
                .licensePlate(normalizeIdentifier(request.licensePlate()))
                .driverLicenseNumber(normalizeIdentifier(
                        request.driverLicenseNumber()
                ))
                .identityImageFrontUrl(finalKey(
                        images,
                        ShipperProfileDocumentType.IDENTITY_FRONT
                ))
                .identityImageBackUrl(finalKey(
                        images,
                        ShipperProfileDocumentType.IDENTITY_BACK
                ))
                .driverLicenseFrontUrl(finalKey(
                        images,
                        ShipperProfileDocumentType.DRIVER_LICENSE_FRONT
                ))
                .vehicleRegistrationUrl(finalKey(
                        images,
                        ShipperProfileDocumentType.VEHICLE_REGISTRATION
                ))
                .build();

        registration = registrationRepository.saveAndFlush(registration);

        return onboardingMapper.toResponse(
                registration,
                shipper.getAccessStatus(),
                shipper.getOnboardingStatus()
        );
    }

    private void moveImagesToFinal(
            Map<ShipperProfileDocumentType, ShipperProfileImageKeys> images
    ) {
        for (ShipperProfileDocumentType documentType
                : ShipperProfileDocumentType.values()) {
            ShipperProfileImageKeys keys = requireKeys(
                    images,
                    documentType
            );

            objectStorageService.move(
                    keys.tempObjectKey(),
                    keys.finalObjectKey()
            );
        }
    }

    private String finalKey(
            Map<ShipperProfileDocumentType, ShipperProfileImageKeys> images,
            ShipperProfileDocumentType documentType
    ) {
        return requireKeys(images, documentType).finalObjectKey();
    }

    private ShipperProfileImageKeys requireKeys(
            Map<ShipperProfileDocumentType, ShipperProfileImageKeys> images,
            ShipperProfileDocumentType documentType
    ) {
        ShipperProfileImageKeys keys = images.get(documentType);

        if (keys == null) {
            throw new IllegalStateException(
                    "Missing Shipper profile image keys for "
                            + documentType
            );
        }

        return keys;
    }

    private void validateCompleteImageSet(
            Map<ShipperProfileDocumentType, ShipperProfileImageKeys> images
    ) {
        if (images == null) {
            throw new IllegalArgumentException(
                    "Shipper profile images must not be null"
            );
        }

        for (ShipperProfileDocumentType documentType
                : ShipperProfileDocumentType.values()) {
            requireKeys(images, documentType);
        }
    }

    private String normalizeIdentifier(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private BusinessException shipperNotFound() {
        return new BusinessException(
                HttpStatus.NOT_FOUND,
                ShipperErrorCode.SHIPPER_NOT_FOUND
        );
    }
}
