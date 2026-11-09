package com.project.delivery.shipper.api.model;

public record BanShipperCommand(
        Long shipperId,
        Long adminId,
        String reason
) {
}