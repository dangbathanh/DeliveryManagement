package com.project.order_and_delivery_management.core.security;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.util.MessageCommon;
import com.project.order_and_delivery_management.user.internal.security.AdminAccountUserDetailsService;
import com.project.order_and_delivery_management.user.internal.security.CustomerUserDetailsService;
import com.project.order_and_delivery_management.user.internal.security.ShipperUserDetailsService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenParser jwtTokenParser;
    private final MessageCommon messageCommon;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        long startedAt = System.currentTimeMillis();

        String correlationId = request.getHeader(
                BaseConstant.CORRELATION_ID_HEADER
        );

        if (!StringUtils.hasText(correlationId)) {
            correlationId = UUID.randomUUID().toString();
        }

        response.setHeader(
                BaseConstant.CORRELATION_ID_HEADER,
                correlationId
        );

        try {
            MDC.put("correlationId", correlationId);

            log.info(
                    "HTTP request started. method={}, uri={}",
                    request.getMethod(),
                    request.getRequestURI()
            );

            authenticateRequest(request);

            filterChain.doFilter(request, response);
        } finally {
            long durationMs = System.currentTimeMillis() - startedAt;

            log.info(
                    "HTTP request completed. method={}, uri={}, status={}, durationMs={}",
                    request.getMethod(),
                    request.getRequestURI(),
                    response.getStatus(),
                    durationMs
            );

            MDC.clear();
        }
    }

    private void authenticateRequest(HttpServletRequest request) {
        String requestToken = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (!StringUtils.hasText(requestToken)) {
            return;
        }

        String bearerPrefix = BaseConstant.JWT_TYPE + BaseConstant.SPACE;

        if (!requestToken.startsWith(bearerPrefix)) {
            return;
        }

        String token = requestToken.substring(bearerPrefix.length());

        try {
            JwtClaims jwtClaims = jwtTokenParser.parseAccessToken(token);

            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                authenticateToken(jwtClaims, request);
            }
        } catch (ExpiredJwtException exception) {
            log.warn("JWT authentication rejected. reason=TOKEN_EXPIRED");

            request.setAttribute(
                    BaseConstant.AUTHENTICATION_ENTRY_POINT_MSG_ATTR,
                    messageCommon.getMessage(ErrorCode.TOKEN_EXPIRED)
            );
        } catch (MalformedJwtException exception) {
            log.warn("JWT authentication rejected. reason=MALFORMED_TOKEN");

            request.setAttribute(
                    BaseConstant.AUTHENTICATION_ENTRY_POINT_MSG_ATTR,
                    messageCommon.getMessage(ErrorCode.TOKEN_INVALID)
            );
        } catch (IllegalArgumentException exception) {
            log.warn("JWT authentication rejected. reason=INVALID_TOKEN");

            request.setAttribute(
                    BaseConstant.AUTHENTICATION_ENTRY_POINT_MSG_ATTR,
                    messageCommon.getMessage(ErrorCode.TOKEN_INVALID)
            );
        } catch (JwtException exception) {
            log.warn(
                    "JWT authentication rejected. reason=INVALID_TOKEN, exceptionType={}",
                    exception.getClass().getSimpleName()
            );

            request.setAttribute(
                    BaseConstant.AUTHENTICATION_ENTRY_POINT_MSG_ATTR,
                    messageCommon.getMessage(ErrorCode.TOKEN_INVALID)
            );
        }
    }

    private void authenticateToken(
            JwtClaims jwtClaims,
            HttpServletRequest request
    ) {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        jwtClaims,
                        null,
                        createAuthorities(jwtClaims)
                );

        authentication.setDetails(
                new WebAuthenticationDetailsSource()
                        .buildDetails(request)
        );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    private Collection<? extends GrantedAuthority> createAuthorities(
            JwtClaims jwtClaims
    ) {
        List<GrantedAuthority> authorities =
                new ArrayList<>();

        authorities.add(
                new SimpleGrantedAuthority(
                        jwtClaims.domain().accountAuthority()
                )
        );

        /*
         * Chỉ nhóm tài khoản Admin mới có role chi tiết.
         * Bỏ qua roles nếu token Customer/Shipper có claim này.
         */
        if (jwtClaims.domain() == AuthDomain.ADMIN) {
            jwtClaims.roles().stream()
                    .map(this::toRoleAuthority)
                    .forEach(authorities::add);
        }

        return List.copyOf(authorities);
    }

    private SimpleGrantedAuthority toRoleAuthority(
            String role
    ) {
        return new SimpleGrantedAuthority(
                "ROLE_" + role
        );
    }

}

