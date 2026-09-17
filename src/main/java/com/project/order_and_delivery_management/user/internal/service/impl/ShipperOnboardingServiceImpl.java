package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.ProcessedImage;
import com.project.order_and_delivery_management.core.service.ObjectStorageService;
import com.project.order_and_delivery_management.user.api.dto.request.SubmitShipperRegistrationFiles;
import com.project.order_and_delivery_management.user.api.dto.request.SubmitShipperRegistrationRequest;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperOnboardingStatusResponse;
import com.project.order_and_delivery_management.user.api.service.ShipperOnboardingService;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.entity.ShipperRegistration;
import com.project.order_and_delivery_management.user.internal.mapper.ShipperOnboardingMapper;
import com.project.order_and_delivery_management.user.internal.model.ShipperProfileDocumentType;
import com.project.order_and_delivery_management.user.internal.model.ShipperProfileImageKeys;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRegistrationRepository;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
import com.project.order_and_delivery_management.user.internal.service.ShipperOnboardingTransactionalService;
import com.project.order_and_delivery_management.user.internal.service.ShipperProfileImageValidator;
import com.project.order_and_delivery_management.user.internal.util.ShipperProfileStorageKeyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperOnboardingServiceImpl
        implements ShipperOnboardingService {

    private final ShipperRepository shipperRepository;
    private final ShipperRegistrationRepository registrationRepository;
    private final ShipperOnboardingMapper onboardingMapper;
    private final ShipperProfileImageValidator imageValidator;
    private final ObjectStorageService objectStorageService;
    private final ShipperOnboardingTransactionalService transactionalService;

    @Override
    public ShipperOnboardingStatusResponse submit(
            AuthDomain domain,
            Long shipperId,
            SubmitShipperRegistrationRequest request,
            SubmitShipperRegistrationFiles files
    ) {
        validateDomain(domain);

        EnumMap<ShipperProfileDocumentType, MultipartFile> imageFiles =
                createImageFileMap(files);

        EnumMap<ShipperProfileDocumentType, ProcessedImage>
                processedImages = validateImages(imageFiles);

        EnumMap<ShipperProfileDocumentType, ShipperProfileImageKeys>
                uploadedImages =
                new EnumMap<>(ShipperProfileDocumentType.class);

        try {
            uploadImagesToTemp(
                    processedImages,
                    uploadedImages
            );

            ShipperOnboardingStatusResponse response =
                    transactionalService.submit(
                            shipperId,
                            request,
                            Map.copyOf(uploadedImages)
                    );

            log.info(
                    "Shipper onboarding submitted. "
                            + "shipperId={}, registrationId={}, status={}",
                    shipperId,
                    response.registrationId(),
                    response.registrationStatus()
            );

            return response;
        } catch (RuntimeException exception) {
            cleanupImages(uploadedImages);
            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ShipperOnboardingStatusResponse getStatus(
            AuthDomain domain,
            Long shipperId
    ) {
        validateDomain(domain);

        Shipper shipper = shipperRepository.findById(shipperId)
                .orElseThrow(this::shipperNotFound);

        Optional<ShipperRegistration> latestRegistration =
                registrationRepository
                        .findFirstByShipper_IdOrderByCreatedAtDesc(
                                shipperId
                        );

        if (latestRegistration.isEmpty()) {
            return new ShipperOnboardingStatusResponse(
                    null,
                    null,
                    shipper.getAccountStatus(),
                    null,
                    null
            );
        }

        return onboardingMapper.toResponse(
                latestRegistration.get(),
                shipper.getAccountStatus()
        );
    }

    private EnumMap<ShipperProfileDocumentType, MultipartFile>
    createImageFileMap(
            SubmitShipperRegistrationFiles files
    ) {
        if (files == null) {
            throw new IllegalArgumentException(
                    "Shipper registration files must not be null"
            );
        }

        EnumMap<ShipperProfileDocumentType, MultipartFile>
                imageFiles =
                new EnumMap<>(ShipperProfileDocumentType.class);

        imageFiles.put(
                ShipperProfileDocumentType.IDENTITY_FRONT,
                files.identityImageFront()
        );

        imageFiles.put(
                ShipperProfileDocumentType.IDENTITY_BACK,
                files.identityImageBack()
        );

        imageFiles.put(
                ShipperProfileDocumentType.DRIVER_LICENSE_FRONT,
                files.driverLicenseFront()
        );

        imageFiles.put(
                ShipperProfileDocumentType.VEHICLE_REGISTRATION,
                files.vehicleRegistration()
        );

        return imageFiles;
    }

    private EnumMap<ShipperProfileDocumentType, ProcessedImage>
    validateImages(
            Map<ShipperProfileDocumentType, MultipartFile>
                    imageFiles
    ) {
        EnumMap<ShipperProfileDocumentType, ProcessedImage>
                processedImages =
                new EnumMap<>(ShipperProfileDocumentType.class);

        for (ShipperProfileDocumentType documentType
                : ShipperProfileDocumentType.values()) {
            ProcessedImage processedImage =
                    imageValidator.validate(
                            imageFiles.get(documentType),
                            documentType
                    );

            processedImages.put(
                    documentType,
                    processedImage
            );
        }

        return processedImages;
    }

    private void uploadImagesToTemp(
            Map<ShipperProfileDocumentType, ProcessedImage>
                    processedImages,
            EnumMap<ShipperProfileDocumentType,
                    ShipperProfileImageKeys> uploadedImages
    ) {
        for (ShipperProfileDocumentType documentType
                : ShipperProfileDocumentType.values()) {
            ProcessedImage processedImage =
                    processedImages.get(documentType);

            if (processedImage == null) {
                throw new IllegalStateException(
                        "Missing processed Shipper profile image for "
                                + documentType
                );
            }

            uploadImageToTemp(
                    documentType,
                    processedImage,
                    uploadedImages
            );
        }
    }

    private void uploadImageToTemp(
            ShipperProfileDocumentType documentType,
            ProcessedImage processedImage,
            EnumMap<ShipperProfileDocumentType,
                    ShipperProfileImageKeys> uploadedImages
    ) {
        String tempObjectKey =
                ShipperProfileStorageKeyFactory.createTemp(
                        documentType,
                        processedImage.format()
                );

        String finalObjectKey =
                ShipperProfileStorageKeyFactory.toFinal(
                        tempObjectKey
                );

        ShipperProfileImageKeys imageKeys =
                new ShipperProfileImageKeys(
                        tempObjectKey,
                        finalObjectKey
                );

        /*
         * Đưa key vào collection trước khi upload để outer catch
         * vẫn cleanup được nếu upload thất bại một phần.
         */
        uploadedImages.put(documentType, imageKeys);

        ByteArrayInputStream inputStream =
                new ByteArrayInputStream(
                        processedImage.content()
                );

        objectStorageService.upload(
                tempObjectKey,
                inputStream,
                processedImage.contentLength(),
                processedImage.format().getContentType()
        );
    }

    private void cleanupImages(
            Map<ShipperProfileDocumentType,
                    ShipperProfileImageKeys> images
    ) {
        for (Map.Entry<ShipperProfileDocumentType,
                ShipperProfileImageKeys> entry
                : images.entrySet()) {
            cleanupObject(
                    entry.getKey(),
                    "temp",
                    entry.getValue().tempObjectKey()
            );

            cleanupObject(
                    entry.getKey(),
                    "final",
                    entry.getValue().finalObjectKey()
            );
        }
    }

    private void cleanupObject(
            ShipperProfileDocumentType documentType,
            String phase,
            String objectKey
    ) {
        try {
            objectStorageService.delete(objectKey);
        } catch (RuntimeException cleanupException) {
            log.error(
                    "Failed to clean up Shipper profile object. "
                            + "documentType={}, phase={}",
                    documentType,
                    phase,
                    cleanupException
            );
        }
    }

    private void validateDomain(AuthDomain domain) {
        if (domain != AuthDomain.SHIPPER) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCESS_DENIED
            );
        }
    }

    private BusinessException shipperNotFound() {
        return new BusinessException(
                HttpStatus.NOT_FOUND,
                ErrorCode.SHIPPER_NOT_FOUND
        );
    }
}