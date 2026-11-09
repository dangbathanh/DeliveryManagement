package com.project.delivery.shipper.internal.security;

import com.project.delivery.shipper.api.model.ShipperAccessStatus;

public record ShipperAuthenticationSnapshot(
        Long id,
        String phoneNumber,
        String password,
        String fullName,
        ShipperAccessStatus accessStatus
) {
}
