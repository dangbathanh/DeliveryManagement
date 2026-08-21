package com.project.order_and_delivery_management.core.util;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;

import java.nio.charset.StandardCharsets;

public class ResponseUtils {
    private ResponseUtils() {
    }

    public static <T> ResponseEntity<ApiResponse<T>> success(T body) {
        ApiResponse<T> apiResponse = ApiResponse.<T>builder()
                .code(BaseConstant.COMMON_SUCCESS_CODE)
                .message(BaseConstant.COMMON_SUCCESS_MSG)
                .data(body)
                .build();
        return new ResponseEntity<>(apiResponse, HttpStatus.OK);
    }

    public static <T> ResponseEntity<ApiResponse<T>> success(
            T body,
            HttpStatus status
    ) {
        ApiResponse<T> apiResponse = ApiResponse.<T>builder()
                .code(BaseConstant.COMMON_SUCCESS_CODE)
                .message(BaseConstant.COMMON_SUCCESS_MSG)
                .data(body)
                .build();

        return new ResponseEntity<>(apiResponse, status);
    }

    public static <T> ResponseEntity<ApiResponse<T>> error(HttpStatus httpStatus, String code, String message) {
        ApiResponse<T> responseData = ApiResponse.<T>builder()
                .code(code)
                .message(message)
                .build();
        return new ResponseEntity<>(responseData, httpStatus);
    }

    public static <T> ResponseEntity<ApiResponse<T>> error(HttpStatus httpStatus, String code, T content) {
        ApiResponse<T> responseData = ApiResponse.<T>builder()
                .code(code)
                .data(content)
                .build();
        return new ResponseEntity<>(responseData, httpStatus);
    }


    public static ResponseEntity<ByteArrayResource> downloadFile(String fileName, ByteArrayResource byteArrayResource) {
        ContentDisposition contentDisposition = ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .header(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, HttpHeaders.CONTENT_DISPOSITION)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(byteArrayResource);
    }
}
