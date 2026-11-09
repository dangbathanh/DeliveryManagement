package com.project.delivery.customer.api.dto.response;

import java.math.BigDecimal;

public record CustomerOrderCreationContext(
        Long customerId,
        String senderName,
        String senderPhone,
        String pickupDetailAddress,
        String pickupMapAddress,
        String pickupProvinceCode,
        BigDecimal pickupLatitude,
        BigDecimal pickupLongitude
) {
}
