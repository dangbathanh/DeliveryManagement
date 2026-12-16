package com.project.delivery.core.constant;

public enum DeliveryServiceType {
    MOTORBIKE(RoutingTravelMode.TWO_WHEELER);

    private final RoutingTravelMode travelMode;

    DeliveryServiceType(RoutingTravelMode travelMode) {
        this.travelMode = travelMode;
    }

    public RoutingTravelMode travelMode() {
        return travelMode;
    }
}
