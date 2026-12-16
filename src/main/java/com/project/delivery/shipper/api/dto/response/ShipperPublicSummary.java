package com.project.delivery.shipper.api.dto.response;

import java.math.BigDecimal;

public record ShipperPublicSummary(
        Long shipperId,
        String fullName,
        String vehicleType,
        String licensePlate,
        String phoneNumber,
        BigDecimal rating,
        Integer ratingCount
) {

    public ShipperPublicSummary withoutContact() {
        return new ShipperPublicSummary(
                shipperId,
                fullName,
                vehicleType,
                null,
                null,
                rating,
                ratingCount
        );
    }
}
