package com.project.delivery.customer.api.dto.response;

import java.math.BigDecimal;

public record CustomerAddressResponse(
        Long id,
        String contactName,
        String contactPhone,
        String detailAddress,
        String mapAddress,
        String provinceCode,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean isDefault
) {
}
