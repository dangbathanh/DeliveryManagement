package com.project.delivery.shipper.api.service;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.shipper.api.dto.request.ShipperLoginRequest;

public interface ShipperLoginService {

    AuthTokenResponse login(ShipperLoginRequest request);
}