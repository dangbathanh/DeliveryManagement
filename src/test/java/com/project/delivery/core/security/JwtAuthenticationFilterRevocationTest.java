package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.util.MessageCommon;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;

import java.security.Key;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterRevocationTest {

    private final JwtConfig config = JwtTestConfigs.jwtConfig();
    private final Key key = config.jwtSigningKey();
    private final JwtTokenGenerator generator = new JwtTokenGenerator(config, key);
    private final MessageCommon messageCommon = mock(MessageCommon.class);
    private final AccessTokenRevocationService revocation = mock(AccessTokenRevocationService.class);

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(
                new JwtTokenParser(config, key),
                messageCommon,
                revocation,
                JsonMapper.builder().build()
        );
        when(messageCommon.getMessage(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void activeToken_authenticates() throws Exception {
        when(revocation.isRevoked(any())).thenReturn(false);
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request(), new MockHttpServletResponse(), chain);

        assertNotNull(chain.getRequest());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void revokedToken_isNotAuthenticated() throws Exception {
        when(revocation.isRevoked(any())).thenReturn(true);
        MockHttpServletRequest request = request();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertNotNull(chain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(ErrorCode.TOKEN_INVALID, request.getAttribute(BaseConstant.AUTHENTICATION_ENTRY_POINT_MSG_ATTR));
    }

    @Test
    void redisFailure_failsClosedWith503() throws Exception {
        when(revocation.isRevoked(any())).thenThrow(new QueryTimeoutException("Redis timeout"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request(), response, chain);

        assertNull(chain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(503, response.getStatus());
        assertTrue(response.getContentAsString().contains(ErrorCode.SERVICE_UNAVAILABLE));
    }

    private MockHttpServletRequest request() {
        String token = generator.generateAccessToken(42L, AccountType.CUSTOMER, Set.of(), UUID.randomUUID(), Instant.now());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/customer/profile");
        request.addHeader(HttpHeaders.AUTHORIZATION, BaseConstant.JWT_TYPE + BaseConstant.SPACE + token);
        return request;
    }
}
