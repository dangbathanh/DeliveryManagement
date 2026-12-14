package com.project.delivery.pricing.internal.repository.projection;

import com.project.delivery.core.constant.ShippingRateCardStatus;

public interface ActiveRateCardView {

    Long getId();

    String getCode();

    long getVersionNumber();

    ShippingRateCardStatus getStatus();

    String getCurrency();

    long getBaseDistanceMeters();

    long getBaseFee();
}
