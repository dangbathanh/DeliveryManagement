package com.project.order_and_delivery_management.core.model;

import com.project.order_and_delivery_management.core.constant.SupportedImageFormat;

public record ProcessedImage(
        byte[] content,
        SupportedImageFormat format
) {

    public ProcessedImage {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException(
                    "Processed image content must not be empty"
            );
        }

        if (format == null) {
            throw new IllegalArgumentException(
                    "Processed image format is required"
            );
        }
    }

    public long contentLength() {
        return content.length;
    }
}