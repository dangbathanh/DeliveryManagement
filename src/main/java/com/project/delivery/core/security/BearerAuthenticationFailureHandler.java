package com.project.delivery.core.security;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.MessageCommon;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class BearerAuthenticationFailureHandler implements AuthenticationFailureHandler {

    private final JwtAuthenticationEntryPoint authenticationEntryPoint;
    private final MessageCommon messageCommon;
    private final ObjectMapper objectMapper;

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        if (!(exception instanceof AuthenticationServiceException)) {
            authenticationEntryPoint.commence(request, response, exception);
            return;
        }

        log.error("Access token check failed. reason=DEPENDENCY_UNAVAILABLE", exception);

        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        ApiResponse<Object> apiResponse = ApiResponse.<Object>builder()
                .code(ErrorCode.SERVICE_UNAVAILABLE)
                .message(messageCommon.getMessage(ErrorCode.SERVICE_UNAVAILABLE))
                .build();

        objectMapper.writeValue(response.getOutputStream(), apiResponse);
    }
}
