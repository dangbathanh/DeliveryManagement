package com.project.order_and_delivery_management.core.security;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.model.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private final ObjectMapper objectMapper;

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            @NonNull AuthenticationException authException
    ) throws IOException {

        String authenticationMessage = (String) request.getAttribute(
                BaseConstant.AUTHENTICATION_ENTRY_POINT_MSG_ATTR
        );

        String finalMessage = authenticationMessage != null
                ? authenticationMessage
                : authException.getMessage();

        log.warn(
                "HTTP authentication rejected. method={}, uri={}, reason={}",
                request.getMethod(),
                request.getRequestURI(),
                authenticationMessage != null
                        ? "INVALID_OR_EXPIRED_TOKEN"
                        : "AUTHENTICATION_REQUIRED"
        );

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        ApiResponse<Object> apiResponse = ApiResponse.<Object>builder()
                .code(ErrorCode.TOKEN_INVALID)
                .message(finalMessage)
                .build();

        objectMapper.writeValue(response.getOutputStream(), apiResponse);
    }
}
