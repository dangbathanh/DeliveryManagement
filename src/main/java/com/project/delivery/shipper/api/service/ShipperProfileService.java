package com.project.delivery.shipper.api.service;

import com.project.delivery.shipper.api.dto.response.ShipperProfileResponse;

public interface ShipperProfileService {

    ShipperProfileResponse getProfile(Long shipperId);
}
