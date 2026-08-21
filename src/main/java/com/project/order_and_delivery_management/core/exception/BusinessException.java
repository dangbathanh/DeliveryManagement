package com.project.order_and_delivery_management.core.exception;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;

@Getter
@FieldDefaults(
        level = AccessLevel.PRIVATE,
        makeFinal = true
)
public class BusinessException extends RuntimeException {

    HttpStatus httpStatus;
    String code;
    transient Object[] params;

    public BusinessException(
            String code,
            Object... params
    ) {
        this(
                HttpStatus.BAD_REQUEST,
                code,
                params
        );
    }

    public BusinessException(
            HttpStatus httpStatus,
            String code,
            Object... params
    ) {
        super(code);
        this.httpStatus = httpStatus;
        this.code = code;
        this.params = params;
    }
}