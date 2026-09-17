package com.project.order_and_delivery_management.core.constant;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SupportedImageFormat {

    JPEG("image/jpeg", "jpg", "jpg"),
    PNG("image/png", "png", "png");

    private final String contentType;
    private final String extension;
    private final String imageIoFormat;
}