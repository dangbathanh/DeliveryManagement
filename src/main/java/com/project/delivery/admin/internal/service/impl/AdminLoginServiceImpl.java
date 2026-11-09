package com.project.delivery.admin.internal.service.impl;

import com.project.delivery.admin.api.dto.request.AdminLoginRequest;
import com.project.delivery.admin.api.service.AdminLoginService;
import com.project.delivery.admin.api.service.AdminSessionService;
import com.project.delivery.admin.internal.security.AdminAccountUserDetails;
import com.project.delivery.auth.api.dto.response.AuthTokenResponse;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminLoginServiceImpl implements AdminLoginService {

    @Qualifier("adminAuthManager")
    private final AuthenticationManager adminAuthManager;

    private final AdminSessionService adminSessionService;

    @Override
    public AuthTokenResponse login(AdminLoginRequest request) {
        Authentication authentication = authenticate(request.email(), request.password());
        AdminAccountUserDetails userDetails =
                (AdminAccountUserDetails) authentication.getPrincipal();

        AuthTokenResponse response = adminSessionService.create(userDetails.getId());

        log.info("Admin login completed. adminId={}", userDetails.getId());
        return response;
    }

    private Authentication authenticate(String email, String password) {
        try {
            return adminAuthManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, password)
            );
        } catch (DisabledException exception) {
            log.warn("Admin login rejected. reason=ACCOUNT_INACTIVE");
            throw new BusinessException(HttpStatus.FORBIDDEN, ErrorCode.ACCOUNT_INACTIVE);
        } catch (BadCredentialsException exception) {
            log.warn("Admin login rejected. reason=BAD_CREDENTIALS");
            throw new BusinessException(HttpStatus.UNAUTHORIZED, ErrorCode.BAD_CREDENTIALS);
        }
    }
}
