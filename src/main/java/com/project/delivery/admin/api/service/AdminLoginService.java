package com.project.delivery.admin.api.service;

import com.project.delivery.admin.api.dto.request.AdminLoginRequest;
import com.project.delivery.auth.api.dto.response.AuthTokenResponse;

public interface AdminLoginService {

    AuthTokenResponse login(AdminLoginRequest request);
}
