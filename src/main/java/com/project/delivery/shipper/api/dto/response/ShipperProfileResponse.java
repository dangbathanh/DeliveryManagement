package com.project.delivery.shipper.api.dto.response;

public record ShipperProfileResponse(
        String fullName,
        String phoneNumber,
        String email,
        String vehicleType,
        String licensePlate
) {
}
