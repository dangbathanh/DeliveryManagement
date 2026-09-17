package com.project.order_and_delivery_management.core.service;

import com.project.order_and_delivery_management.core.constant.ImageValidationFailure;
import com.project.order_and_delivery_management.core.constant.SupportedImageFormat;
import com.project.order_and_delivery_management.core.exception.ImageValidationException;
import com.project.order_and_delivery_management.core.model.ProcessedImage;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class DefaultImageProcessingService
        implements ImageProcessingService {

    @Override
    public ProcessedImage process(
            MultipartFile file,
            long maximumSizeBytes
    ) {
        requireMaximumSize(maximumSizeBytes);

        if (file == null || file.isEmpty()) {
            throw new ImageValidationException(
                    ImageValidationFailure.REQUIRED
            );
        }

        if (file.getSize() > maximumSizeBytes) {
            throw new ImageValidationException(
                    ImageValidationFailure.SIZE_EXCEEDED
            );
        }

        try {
            byte[] source = file.getBytes();
            SupportedImageFormat format = detectFormat(source);
            byte[] normalized = normalize(source, format);

            if (normalized.length > maximumSizeBytes) {
                throw new ImageValidationException(
                        ImageValidationFailure.SIZE_EXCEEDED
                );
            }

            return new ProcessedImage(normalized, format);
        } catch (ImageValidationException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new ImageValidationException(
                    ImageValidationFailure.INVALID,
                    exception
            );
        }
    }

    private byte[] normalize(
            byte[] source,
            SupportedImageFormat format
    ) throws IOException {
        BufferedImage decoded;

        try (ByteArrayInputStream input =
                     new ByteArrayInputStream(source)) {
            decoded = ImageIO.read(input);
        }

        if (decoded == null
                || decoded.getWidth() <= 0
                || decoded.getHeight() <= 0) {
            throw new ImageValidationException(
                    ImageValidationFailure.INVALID
            );
        }

        BufferedImage writable = decoded;

        if (format == SupportedImageFormat.JPEG
                && decoded.getType() != BufferedImage.TYPE_INT_RGB) {
            writable = new BufferedImage(
                    decoded.getWidth(),
                    decoded.getHeight(),
                    BufferedImage.TYPE_INT_RGB
            );

            Graphics2D graphics = writable.createGraphics();

            try {
                graphics.drawImage(decoded, 0, 0, null);
            } finally {
                graphics.dispose();
            }
        }

        try (ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {
            boolean written = ImageIO.write(
                    writable,
                    format.getImageIoFormat(),
                    output
            );

            if (!written) {
                throw new ImageValidationException(
                        ImageValidationFailure.INVALID
                );
            }

            return output.toByteArray();
        } finally {
            decoded.flush();

            if (writable != decoded) {
                writable.flush();
            }
        }
    }

    private SupportedImageFormat detectFormat(byte[] source) {
        if (isJpeg(source)) {
            return SupportedImageFormat.JPEG;
        }

        if (isPng(source)) {
            return SupportedImageFormat.PNG;
        }

        throw new ImageValidationException(
                ImageValidationFailure.FORMAT_UNSUPPORTED
        );
    }

    private boolean isJpeg(byte[] bytes) {
        return bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] bytes) {
        return bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && (bytes[1] & 0xFF) == 0x50
                && (bytes[2] & 0xFF) == 0x4E
                && (bytes[3] & 0xFF) == 0x47
                && (bytes[4] & 0xFF) == 0x0D
                && (bytes[5] & 0xFF) == 0x0A
                && (bytes[6] & 0xFF) == 0x1A
                && (bytes[7] & 0xFF) == 0x0A;
    }

    private void requireMaximumSize(long maximumSizeBytes) {
        if (maximumSizeBytes <= 0) {
            throw new IllegalArgumentException(
                    "Maximum image size must be greater than zero"
            );
        }
    }
}