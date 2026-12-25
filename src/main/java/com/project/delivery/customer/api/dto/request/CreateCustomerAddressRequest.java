package com.project.delivery.customer.api.dto.request;

import com.project.delivery.core.constant.BaseConstant;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateCustomerAddressRequest(
        @NotBlank
        @Size(max = BaseConstant.CUSTOMER_ADDRESS_CONTACT_NAME_MAX_LENGTH)
        String contactName,

        @NotBlank
        @Size(max = BaseConstant.CUSTOMER_ADDRESS_CONTACT_PHONE_MAX_LENGTH)
        @Pattern(regexp = BaseConstant.ORDER_CONTACT_PHONE_PATTERN)
        String contactPhone,

        @NotBlank
        @Size(max = BaseConstant.CUSTOMER_ADDRESS_DETAIL_MAX_LENGTH)
        String detailAddress,

        @NotBlank
        @Size(max = BaseConstant.CUSTOMER_ADDRESS_MAP_MAX_LENGTH)
        String mapAddress,

        @NotNull
        @Digits(integer = 2, fraction = 8)
        @DecimalMin("-90.0")
        @DecimalMax("90.0")
        BigDecimal latitude,

        @NotNull
        @Digits(integer = 3, fraction = 8)
        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        BigDecimal longitude,

        @Schema(defaultValue = "false")
        Boolean setAsDefault
) {
}
