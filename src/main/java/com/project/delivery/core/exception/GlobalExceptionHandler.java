package com.project.delivery.core.exception;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.ConstraintViolationUtils;
import com.project.delivery.core.util.MessageCommon;
import com.project.delivery.core.util.ResponseUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.http.HttpStatus.*;

@RestControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class GlobalExceptionHandler {

    private final MessageCommon messageCommon;

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Object>> handleBusinessException(
            BusinessException exception
    ) {
        String localizedMessage = messageCommon.getMessage(
                exception.getCode(),
                exception.getParams()
        );

        return ResponseUtils.error(
                exception.getHttpStatus(),
                exception.getCode(),
                localizedMessage
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String i18nKey = error.getDefaultMessage();
            String localizedMsg = messageCommon.getMessage(i18nKey);

            errors.put(fieldName, localizedMsg);
        });

        return ResponseUtils.error(BAD_REQUEST, ErrorCode.VALIDATE_ERROR, errors);
    }


    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleDataIntegrityViolation(
            DataIntegrityViolationException exception
    ) {
        String constraintName =
                ConstraintViolationUtils.constraintName(exception);

        log.error(
                "Database integrity violation constraintName={}",
                constraintName,
                exception
        );

        return ResponseUtils.error(
                CONFLICT,
                ErrorCode.CONSTRAINT_ERROR,
                messageCommon.getMessage(ErrorCode.CONSTRAINT_ERROR)
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Object>> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception
    ) {
        Throwable cause = exception.getCause() != null
                ? exception.getCause()
                : exception;

        log.warn(
                "Malformed JSON request causeType={}",
                cause.getClass().getName(),
                exception
        );

        return ResponseUtils.error(
                BAD_REQUEST,
                ErrorCode.MALFORMED_JSON,
                messageCommon.getMessage("system.error_malformed_json")
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = messageCommon.getMessage("system.error_type_mismatch", ex.getName());
        return ResponseUtils.error(BAD_REQUEST, "TYPE_MISMATCH", message);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return ResponseUtils.error(METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", ex.getMessage());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleHttpMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        return ResponseUtils.error(UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE", messageCommon.getMessage("error.unsupported_media_type"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Object>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseUtils.error(FORBIDDEN, ErrorCode.ACCESS_DENIED, messageCommon.getMessage(ErrorCode.ACCESS_DENIED));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Object>> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException ex) {
        log.warn("User tried to upload a file that exceeds the maximum allowed size: {}", ex.getMessage());
        String localizedMessage = messageCommon.getMessage(ErrorCode.FILE_SIZE_EXCEED);

        return ResponseUtils.error(CONTENT_TOO_LARGE, ErrorCode.FILE_SIZE_EXCEED, localizedMessage);
    }

    @ExceptionHandler(RoutingProviderException.class)
    public ResponseEntity<ApiResponse<Object>> handleRoutingProviderException(
            RoutingProviderException exception
    ) {
        log.error("Routing provider request failed", exception);

        return ResponseUtils.error(
                SERVICE_UNAVAILABLE,
                ErrorCode.ROUTING_PROVIDER_UNAVAILABLE,
                messageCommon.getMessage(ErrorCode.ROUTING_PROVIDER_UNAVAILABLE)
        );
    }

    @ExceptionHandler(PaymentProviderException.class)
    public ResponseEntity<ApiResponse<Object>>
    handlePaymentProviderException(
            PaymentProviderException exception
    ) {
        log.error("Payment provider request failed", exception);

        return ResponseUtils.error(
                SERVICE_UNAVAILABLE,
                ErrorCode.PAYMENT_PROVIDER_UNAVAILABLE,
                messageCommon.getMessage(
                        ErrorCode.PAYMENT_PROVIDER_UNAVAILABLE
                )
        );
    }

    @ExceptionHandler(IdentityProviderException.class)
    public ResponseEntity<ApiResponse<Object>> handleIdentityProviderException(
            IdentityProviderException exception
    ) {
        log.error("Identity provider request failed", exception);

        return ResponseUtils.error(
                SERVICE_UNAVAILABLE,
                ErrorCode.SERVICE_UNAVAILABLE,
                messageCommon.getMessage(ErrorCode.SERVICE_UNAVAILABLE)
        );
    }

    @ExceptionHandler({
            RedisConnectionFailureException.class,
            QueryTimeoutException.class
    })
    public ResponseEntity<ApiResponse<Object>> handleServiceUnavailable(
            DataAccessException exception
    ) {
        log.error(
                "Backing service unavailable. exceptionType={}",
                exception.getClass().getName(),
                exception
        );

        return ResponseUtils.error(
                SERVICE_UNAVAILABLE,
                ErrorCode.SERVICE_UNAVAILABLE,
                messageCommon.getMessage(ErrorCode.SERVICE_UNAVAILABLE)
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleGenericException(
            Exception exception
    ) {
        log.error(
                "Unhandled system exception. exceptionType={}",
                exception.getClass().getName(),
                exception
        );
        String message = messageCommon.getMessage(ErrorCode.SYSTEM_ERROR);
        return ResponseUtils.error(
                INTERNAL_SERVER_ERROR,
                ErrorCode.SYSTEM_ERROR,
                message
        );
    }


}
