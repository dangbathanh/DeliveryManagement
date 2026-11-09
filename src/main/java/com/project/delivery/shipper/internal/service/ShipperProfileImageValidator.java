package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.exception.ImageValidationException;
import com.project.delivery.core.model.ProcessedImage;
import com.project.delivery.core.service.ImageProcessingService;
import com.project.delivery.shipper.internal.constant.ShipperConstant;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.model.ShipperProfileDocumentType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
@RequiredArgsConstructor
public class ShipperProfileImageValidator {

    private final ImageProcessingService imageProcessingService;

    public ProcessedImage validate(
            MultipartFile file,
            ShipperProfileDocumentType documentType
    ) {
        if (documentType == null) {
            throw new IllegalArgumentException(
                    "Document type must not be null"
            );
        }

        try {
            return imageProcessingService.process(
                    file,
                    ShipperConstant.SHIPPER_PROFILE_IMAGE_MAX_SIZE_BYTES
            );
        } catch (ImageValidationException exception) {
            throw new BusinessException(
                    switch (exception.getFailure()) {
                        case REQUIRED ->
                                ShipperErrorCode.PROFILE_IMAGE_REQUIRED;
                        case SIZE_EXCEEDED ->
                                ShipperErrorCode.PROFILE_IMAGE_SIZE_EXCEEDED;
                        case FORMAT_UNSUPPORTED ->
                                ShipperErrorCode.PROFILE_IMAGE_FORMAT_UNSUPPORTED;
                        case INVALID ->
                                ShipperErrorCode.PROFILE_IMAGE_INVALID;
                    },
                    documentType.getKeySegment()
            );
        }
    }
}
