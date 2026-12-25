package com.project.delivery.order.api.dto.response;

import java.math.BigDecimal;

public record CustomerOrderShipperResponse(
        String fullName,
        String vehicleType,
        String licensePlate,
        String phoneNumber,
        BigDecimal rating,
        Integer ratingCount
) {
}
