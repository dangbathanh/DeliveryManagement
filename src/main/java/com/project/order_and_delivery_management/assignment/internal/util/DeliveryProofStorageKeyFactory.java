package com.project.order_and_delivery_management.assignment.internal.util;

import com.project.order_and_delivery_management.core.constant.DeliveryProofType;
import com.project.order_and_delivery_management.core.constant.SupportedImageFormat;

import java.util.Locale;
import java.util.UUID;

public final class DeliveryProofStorageKeyFactory {

    private static final String TEMP_PREFIX =
            "temp/delivery-proofs/";

    private static final String FINAL_PREFIX =
            "delivery-proofs/";

    private DeliveryProofStorageKeyFactory() {
    }

    public static String createTemp(
            SupportedImageFormat format
    ) {
        requireFormat(format);

        return TEMP_PREFIX
                + UUID.randomUUID()
                + "."
                + format.getExtension();
    }

    public static String createFinal(
            Long assignmentId,
            DeliveryProofType proofType,
            SupportedImageFormat format
    ) {
        if (assignmentId == null || assignmentId <= 0) {
            throw new IllegalArgumentException(
                    "Assignment ID must be greater than zero"
            );
        }

        if (proofType == null) {
            throw new IllegalArgumentException(
                    "Delivery proof type is required"
            );
        }

        requireFormat(format);

        return FINAL_PREFIX
                + assignmentId
                + "/"
                + proofType.name().toLowerCase(Locale.ROOT)
                + "/"
                + UUID.randomUUID()
                + "."
                + format.getExtension();
    }

    private static void requireFormat(
            SupportedImageFormat format
    ) {
        if (format == null) {
            throw new IllegalArgumentException(
                    "Image format is required"
            );
        }
    }
}