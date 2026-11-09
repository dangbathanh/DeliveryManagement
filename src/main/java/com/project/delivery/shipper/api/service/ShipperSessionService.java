package com.project.delivery.shipper.api.service;

import com.project.delivery.auth.api.dto.response.AuthTokenResponse;

public interface ShipperSessionService {

    AuthTokenResponse rotate(String refreshToken);

    void revoke(String refreshToken);
}
