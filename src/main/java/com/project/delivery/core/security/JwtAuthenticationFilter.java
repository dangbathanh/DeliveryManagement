package com.project.delivery.core.security;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.MessageCommon;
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
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenParser jwtTokenParser;
    private final MessageCommon messageCommon;
    private final AccessTokenRevocationService accessTokenRevocationService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            authenticateRequest(request);
        } catch (DataAccessException exception) {
            log.error("JWT revocation check failed. reason=REDIS_UNAVAILABLE", exception);
            writeServiceUnavailable(response);
            return;
        }

        filterChain.doFilter(request, response);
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

            if (accessTokenRevocationService.isRevoked(jwtClaims)) {
                log.warn("JWT authentication rejected. reason=TOKEN_REVOKED");

                request.setAttribute(
                        BaseConstant.AUTHENTICATION_ENTRY_POINT_MSG_ATTR,
                        messageCommon.getMessage(ErrorCode.TOKEN_INVALID)
                );
                return;
            }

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

    private void writeServiceUnavailable(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        ApiResponse<Object> apiResponse = ApiResponse.<Object>builder()
                .code(ErrorCode.SERVICE_UNAVAILABLE)
                .message(messageCommon.getMessage(ErrorCode.SERVICE_UNAVAILABLE))
                .build();

        objectMapper.writeValue(response.getOutputStream(), apiResponse);
    }

    private void authenticateToken(
            JwtClaims jwtClaims,
            HttpServletRequest request
    ) {
        AppPrincipal principal = new AppPrincipal(
                jwtClaims.subjectId(),
                jwtClaims.accountType(),
                jwtClaims.roles()
        );

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        createAuthorities(principal)
                );

        authentication.setDetails(
                new WebAuthenticationDetailsSource()
                        .buildDetails(request)
        );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    private Collection<? extends GrantedAuthority> createAuthorities(
            AppPrincipal principal
    ) {
        List<GrantedAuthority> authorities = new ArrayList<>();

        authorities.add(
                new SimpleGrantedAuthority(
                        principal.accountType().accountAuthority()
                )
        );

        if (principal.accountType() == AccountType.ADMIN) {
            principal.roles().stream()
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

