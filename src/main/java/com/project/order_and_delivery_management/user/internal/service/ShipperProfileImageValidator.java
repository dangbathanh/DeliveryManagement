package com.project.order_and_delivery_management.user.internal.service;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.exception.ImageValidationException;
import com.project.order_and_delivery_management.core.model.ProcessedImage;
import com.project.order_and_delivery_management.core.service.ImageProcessingService;
import com.project.order_and_delivery_management.user.internal.constant.UserConstant;
import com.project.order_and_delivery_management.user.internal.model.ShipperProfileDocumentType;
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
                    UserConstant.SHIPPER_PROFILE_IMAGE_MAX_SIZE_BYTES
            );
        } catch (ImageValidationException exception) {
            throw new BusinessException(
                    switch (exception.getFailure()) {
                        case REQUIRED ->
                                ErrorCode.SHIPPER_PROFILE_IMAGE_REQUIRED;
                        case SIZE_EXCEEDED ->
                                ErrorCode.SHIPPER_PROFILE_IMAGE_SIZE_EXCEEDED;
                        case FORMAT_UNSUPPORTED ->
                                ErrorCode.SHIPPER_PROFILE_IMAGE_FORMAT_UNSUPPORTED;
                        case INVALID ->
                                ErrorCode.SHIPPER_PROFILE_IMAGE_INVALID;
                    },
                    documentType.getKeySegment()
            );
        }
    }
}