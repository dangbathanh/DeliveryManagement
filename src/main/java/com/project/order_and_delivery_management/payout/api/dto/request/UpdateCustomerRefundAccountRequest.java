package com.project.order_and_delivery_management.payout.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateCustomerRefundAccountRequest(

        @NotBlank
        @Pattern(regexp = "\\d{6}")
        @Schema(example = "970422")
        String bankBin,

        @NotBlank
        @Size(min = 6, max = 50)
        @Pattern(regexp = "\\d+")
        @Schema(example = "0123456789")
        String accountNumber
) {
}