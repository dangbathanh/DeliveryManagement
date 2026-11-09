package com.project.delivery.shipper.internal.util;

import com.project.delivery.core.constant.SupportedImageFormat;
import com.project.delivery.shipper.internal.model.ShipperProfileDocumentType;

import java.util.UUID;

import static com.project.delivery.shipper.internal.constant.ShipperConstant.*;

public final class ShipperProfileStorageKeyFactory {

    private ShipperProfileStorageKeyFactory() {
    }

    public static String createTemp(
            ShipperProfileDocumentType documentType,
            SupportedImageFormat imageFormat
    ) {
        if (documentType == null || imageFormat == null) {
            throw new IllegalArgumentException("Document type and image format must not be null");
        }

        String fileName = documentType.getKeySegment()
                + "-"
                + UUID.randomUUID()
                + "."
                + imageFormat.getExtension();

        return TEMP_PREFIX + fileName;
    }

    public static String toFinal(String tempObjectKey) {
        if (tempObjectKey == null || !tempObjectKey.startsWith(TEMP_PREFIX)) {
            throw new IllegalArgumentException("Invalid temporary Shipper profile object key");
        }

        String fileName = tempObjectKey.substring(TEMP_PREFIX.length());

        if (fileName.isBlank()) {
            throw new IllegalArgumentException("Temporary object key must contain a file name");
        }

        return FINAL_PREFIX + fileName;
    }
}