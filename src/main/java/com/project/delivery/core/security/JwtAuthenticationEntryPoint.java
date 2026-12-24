package com.project.delivery.core.security;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.MessageCommon;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final MessageCommon messageCommon;
    private final ObjectMapper objectMapper;

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            @NonNull AuthenticationException authException
    ) throws IOException {
        log.warn(
                "HTTP authentication rejected. method={}, uri={}, reason={}",
                request.getMethod(),
                request.getRequestURI(),
                resolveReason(authException)
        );

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        ApiResponse<Object> apiResponse = ApiResponse.<Object>builder()
                .code(ErrorCode.TOKEN_INVALID)
                .message(resolveMessage(authException))
                .build();

        objectMapper.writeValue(response.getOutputStream(), apiResponse);
    }

    private String resolveReason(AuthenticationException exception) {
        if (exception instanceof CredentialsExpiredException) {
            return "TOKEN_EXPIRED";
        }

        return exception instanceof OAuth2AuthenticationException
                ? "TOKEN_INVALID"
                : "AUTHENTICATION_REQUIRED";
    }

    private String resolveMessage(AuthenticationException exception) {
        if (exception instanceof CredentialsExpiredException) {
            return messageCommon.getMessage(ErrorCode.TOKEN_EXPIRED);
        }

        return exception instanceof OAuth2AuthenticationException
                ? messageCommon.getMessage(ErrorCode.TOKEN_INVALID)
                : exception.getMessage();
    }
}
