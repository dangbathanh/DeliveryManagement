package com.project.order_and_delivery_management.user.api.dto.response;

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