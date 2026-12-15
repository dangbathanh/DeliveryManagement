package com.project.delivery.order.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record OrderAddressRequest(
        @NotBlank
        @Size(max = BaseConstant.ORDER_CONTACT_NAME_MAX_LENGTH)
        String name,

        @NotBlank
        @Size(max = BaseConstant.ORDER_CONTACT_PHONE_MAX_LENGTH)
        @Pattern(regexp = BaseConstant.ORDER_CONTACT_PHONE_PATTERN)
        String phone,

        @NotBlank
        @Size(max = BaseConstant.ORDER_DETAIL_ADDRESS_MAX_LENGTH)
        String address,

        @NotNull
        @Digits(integer = 2, fraction = 8)
        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        BigDecimal latitude,

        @NotNull
        @Digits(integer = 3, fraction = 8)
        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        BigDecimal longitude
) {
}