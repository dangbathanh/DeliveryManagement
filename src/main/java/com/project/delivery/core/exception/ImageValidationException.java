package com.project.delivery.core.exception;

import com.project.delivery.core.constant.ImageValidationFailure;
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