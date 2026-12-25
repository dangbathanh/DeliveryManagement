package com.project.delivery.order.api.dto.response;

import java.math.BigDecimal;

public record OrderAddressResponse(
        String name,
        String phone,
        String address,
        BigDecimal latitude,
        BigDecimal longitude
) {
}
