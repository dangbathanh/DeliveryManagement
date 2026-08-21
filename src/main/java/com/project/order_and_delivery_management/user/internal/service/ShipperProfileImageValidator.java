package com.project.order_and_delivery_management.user.internal.service;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.user.internal.constant.UserConstant;
import com.project.order_and_delivery_management.user.internal.model.ShipperProfileDocumentType;
import com.project.order_and_delivery_management.user.internal.model.SupportedImageFormat;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import static com.project.order_and_delivery_management.user.internal.constant.UserConstant.SIGNATURE_LENGTH;

@Component
public class ShipperProfileImageValidator {

    public SupportedImageFormat validate(
            MultipartFile file,
            ShipperProfileDocumentType documentType
    ) {
        if (documentType == null) {
            throw new IllegalArgumentException("Document type must not be null");
        }

        validateRequired(file, documentType);
        validateSize(file, documentType);

        SupportedImageFormat format = detectFormat(file, documentType);
        validateImageContent(file, documentType);

        return format;
    }

    private void validateRequired(
            MultipartFile file,
            ShipperProfileDocumentType documentType
    ) {
        if (file == null || file.isEmpty()) {
            throw imageException(
                    ErrorCode.SHIPPER_PROFILE_IMAGE_REQUIRED,
                    documentType
            );
        }
    }

    private void validateSize(
            MultipartFile file,
            ShipperProfileDocumentType documentType
    ) {
        if (file.getSize() > UserConstant.SHIPPER_PROFILE_IMAGE_MAX_SIZE_BYTES) {
            throw imageException(
                    ErrorCode.SHIPPER_PROFILE_IMAGE_SIZE_EXCEEDED,
                    documentType
            );
        }
    }

    private SupportedImageFormat detectFormat(
            MultipartFile file,
            ShipperProfileDocumentType documentType
    ) {
        try (InputStream inputStream = file.getInputStream()) {
            byte[] signature = inputStream.readNBytes(SIGNATURE_LENGTH);

            if (isJpeg(signature)) {
                return SupportedImageFormat.JPEG;
            }

            if (isPng(signature)) {
                return SupportedImageFormat.PNG;
            }

            throw imageException(
                    ErrorCode.SHIPPER_PROFILE_IMAGE_FORMAT_UNSUPPORTED,
                    documentType
            );
        } catch (IOException exception) {
            throw imageException(
                    ErrorCode.SHIPPER_PROFILE_IMAGE_INVALID,
                    documentType
            );
        }
    }

    private void validateImageContent(
            MultipartFile file,
            ShipperProfileDocumentType documentType
    ) {
        BufferedImage image = null;

        try (InputStream inputStream = file.getInputStream()) {
            image = ImageIO.read(inputStream);

            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                throw imageException(
                        ErrorCode.SHIPPER_PROFILE_IMAGE_INVALID,
                        documentType
                );
            }
        } catch (IOException exception) {
            throw imageException(
                    ErrorCode.SHIPPER_PROFILE_IMAGE_INVALID,
                    documentType
            );
        } finally {
            if (image != null) {
                image.flush();
            }
        }
    }

    private boolean isJpeg(byte[] signature) {
        return signature.length >= 3
                && (signature[0] & 0xFF) == 0xFF
                && (signature[1] & 0xFF) == 0xD8
                && (signature[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] signature) {
        return signature.length >= 8
                && (signature[0] & 0xFF) == 0x89
                && (signature[1] & 0xFF) == 0x50
                && (signature[2] & 0xFF) == 0x4E
                && (signature[3] & 0xFF) == 0x47
                && (signature[4] & 0xFF) == 0x0D
                && (signature[5] & 0xFF) == 0x0A
                && (signature[6] & 0xFF) == 0x1A
                && (signature[7] & 0xFF) == 0x0A;
    }

    private BusinessException imageException(
            String errorCode,
            ShipperProfileDocumentType documentType
    ) {
        return new BusinessException(
                errorCode,
                documentType.getKeySegment()
        );
    }
}