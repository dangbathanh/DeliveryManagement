package com.project.order_and_delivery_management.core.exception;

import com.project.order_and_delivery_management.core.constant.ImageValidationFailure;
import lombok.Getter;

@Getter
public class ImageValidationException extends RuntimeException {

    private final ImageValidationFailure failure;

    public ImageValidationException(
            ImageValidationFailure failure,
            Throwable cause
    ) {
        super(failure.name(), cause);
        this.failure = failure;
    }

    public ImageValidationException(
            ImageValidationFailure failure
    ) {
        super(failure.name());
        this.failure = failure;
    }
}