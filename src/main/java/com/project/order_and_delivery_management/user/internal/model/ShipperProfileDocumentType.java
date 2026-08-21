package com.project.order_and_delivery_management.user.internal.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ShipperProfileDocumentType {

    IDENTITY_FRONT("identity-front"),
    IDENTITY_BACK("identity-back"),
    DRIVER_LICENSE_FRONT("driver-license-front"),
    VEHICLE_REGISTRATION("vehicle-registration");

    private final String keySegment;
}