package com.project.delivery.shipper.api.model;

public record RestoreShipperCommand(
        Long shipperId,
        Long adminId
) {
}