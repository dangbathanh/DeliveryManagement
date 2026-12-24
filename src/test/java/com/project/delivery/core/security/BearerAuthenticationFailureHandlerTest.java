package com.project.delivery.core.security;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.util.MessageCommon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BearerAuthenticationFailureHandlerTest {

    @Mock
    private MessageCommon messageCommon;

    private BearerAuthenticationFailureHandler handler;

    @BeforeEach
    void setUp() {
        JsonMapper objectMapper = JsonMapper.builder().build();
        when(messageCommon.getMessage(anyString())).thenReturn("message");
        handler = new BearerAuthenticationFailureHandler(
                new JwtAuthenticationEntryPoint(messageCommon, objectMapper),
                messageCommon,
                objectMapper
        );
    }

    @Test
    void onAuthenticationFailure_whenDependencyIsUnavailable_returns503() throws IOException {
        assertResponse(
                new AuthenticationServiceException("Redis is down"),
                503,
                ErrorCode.SERVICE_UNAVAILABLE
        );
    }

    @Test
    void onAuthenticationFailure_whenTokenIsInvalid_returns401() throws IOException {
        assertResponse(
                new InvalidBearerTokenException("invalid"),
                401,
                ErrorCode.TOKEN_INVALID
        );
    }

    private void assertResponse(
            AuthenticationException exception,
            int expectedStatus,
            String expectedCode
    ) throws IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(new MockHttpServletRequest(), response, exception);

        String body = response.getContentAsString();
        assertAll(
                () -> assertEquals(expectedStatus, response.getStatus()),
                () -> assertTrue(body.contains(expectedCode))
        );
    }
}
