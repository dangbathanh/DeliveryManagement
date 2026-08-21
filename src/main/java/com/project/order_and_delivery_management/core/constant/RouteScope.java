package com.project.order_and_delivery_management.core.constant;

public enum RouteScope {

    INTRA_PROVINCE,
    INTER_PROVINCE;

    public static RouteScope fromProvinceCodes(
            String pickupProvinceCode,
            String deliveryProvinceCode
    ) {
        if (pickupProvinceCode == null || pickupProvinceCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Pickup province code must not be blank"
            );
        }

        if (deliveryProvinceCode == null || deliveryProvinceCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Delivery province code must not be blank"
            );
        }

        return pickupProvinceCode.equals(deliveryProvinceCode)
                ? INTRA_PROVINCE
                : INTER_PROVINCE;
    }
}