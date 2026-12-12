package com.project.delivery.realtime.internal.security;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.security.AccessTokenRevocationService;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.security.JwtClaims;
import com.project.delivery.core.security.JwtTokenParser;
import com.project.delivery.realtime.internal.service.DeliveryTrackingRealtimeDispatchService;
import com.project.delivery.realtime.internal.service.RealtimeDispatchService;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.Principal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RealtimeStompChannelInterceptor
        implements ChannelInterceptor {

    private final JwtTokenParser jwtTokenParser;
    private final AccessTokenRevocationService accessTokenRevocationService;

    @Override
    public Message<?> preSend(
            @NonNull Message<?> message,
            @NonNull MessageChannel channel
    ) {
        StompHeaderAccessor accessor =
                StompHeaderAccessor.wrap(message);

        StompCommand command = accessor.getCommand();

        /*
         * STOMP heartbeat không có command.
         */
        if (command == null) {
            return message;
        }

        switch (command) {
            case CONNECT -> authenticate(accessor);
            case SUBSCRIBE -> authorizeSubscription(accessor);

            /*
             * RT-WS-01 chỉ cho server push dữ liệu.
             * Mọi business command tiếp tục đi qua REST.
             */
            case SEND -> throw new AccessDeniedException(
                    "Client STOMP SEND is not allowed"
            );

            case DISCONNECT, UNSUBSCRIBE -> {
                // Không có thêm kiểm tra.
            }

            /*
             * MVP không sử dụng transaction hoặc client ACK
             * ở tầng STOMP.
             */
            default -> throw new AccessDeniedException(
                    "Unsupported STOMP command: " + command
            );
        }

        return message;
    }

    private void authenticate(
            StompHeaderAccessor accessor
    ) {
        String authorizationHeader =
                accessor.getFirstNativeHeader(
                        HttpHeaders.AUTHORIZATION
                );

        String bearerPrefix =
                BaseConstant.JWT_TYPE
                        + BaseConstant.SPACE;

        if (!StringUtils.hasText(authorizationHeader)
                || !authorizationHeader.startsWith(bearerPrefix)) {
            throw new BadCredentialsException(
                    "A Bearer access token is required"
            );
        }

        String token = authorizationHeader.substring(
                bearerPrefix.length()
        );

        if (!StringUtils.hasText(token)) {
            throw new BadCredentialsException(
                    "A Bearer access token is required"
            );
        }

        final JwtClaims claims;

        try {
            claims = jwtTokenParser.parseAccessToken(token);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new BadCredentialsException(
                    "Invalid access token",
                    exception
            );
        }

        if (accessTokenRevocationService.isRevoked(claims)) {
            throw new BadCredentialsException(
                    "Access token has been revoked"
            );
        }

        AppPrincipal principal = new AppPrincipal(
                claims.subjectId(),
                claims.accountType(),
                claims.roles()
        );

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        createAuthorities(principal)
                );

        /*
         * Spring gắn Principal này với WebSocket session
         * và dùng getName() để resolve /user destination.
         */
        accessor.setUser(authentication);

        /*
         * TODO trước khi deploy:
         * JwtTokenParser kiểm tra exp tại thời điểm CONNECT,
         * nhưng JwtClaims hiện không giữ expiresAt. Cần bổ sung
         * cơ chế đóng WebSocket session khi access JWT hết hạn.
         *
         * Hiện tại client local phải reconnect sau khi refresh
         * access token.
         */
    }

    private void authorizeSubscription(
            StompHeaderAccessor accessor
    ) {
        Authentication authentication =
                requireAuthentication(accessor);

        String destination = accessor.getDestination();

        if (!StringUtils.hasText(destination)) {
            throw new AccessDeniedException(
                    "STOMP subscription destination is required"
            );
        }

        if (RealtimeDispatchService.CLIENT_USER_DESTINATION
                .equals(destination)) {
            requireCustomerOrShipper(authentication);
            return;
        }

        if (DeliveryTrackingRealtimeDispatchService.CLIENT_DESTINATION
                .equals(destination)) {
            requireCustomer(authentication);
            return;
        }

        if (RealtimeDispatchService.ADMIN_DESTINATION
                .equals(destination)) {
            requireAdmin(authentication);
            return;
        }

        /*
         * Chặn subscribe trực tiếp vào /queue/**, /topic/**
         * hoặc destination do client tự tạo.
         */
        throw new AccessDeniedException(
                "STOMP subscription destination is not allowed"
        );
    }

    private Authentication requireAuthentication(
            StompHeaderAccessor accessor
    ) {
        Principal user = accessor.getUser();

        if (!(user instanceof Authentication authentication)
                || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "Authenticated WebSocket session is required"
            );
        }

        return authentication;
    }

    private void requireCustomerOrShipper(
            Authentication authentication
    ) {
        boolean allowed =
                hasAuthority(
                        authentication,
                        AccountType.CUSTOMER.accountAuthority()
                )
                        || hasAuthority(
                        authentication,
                        AccountType.SHIPPER.accountAuthority()
                );

        if (!allowed) {
            throw new AccessDeniedException(
                    "Customer or Shipper account is required"
            );
        }
    }

    private void requireCustomer(
            Authentication authentication
    ) {
        if (!hasAuthority(
                authentication,
                AccountType.CUSTOMER.accountAuthority()
        )) {
            throw new AccessDeniedException(
                    "Customer account is required"
            );
        }
    }

    private void requireAdmin(
            Authentication authentication
    ) {
        boolean allowed =
                hasAuthority(
                        authentication,
                        AccountType.ADMIN.accountAuthority()
                )
                        && hasAuthority(
                        authentication,
                        "ROLE_ADMIN"
                );

        if (!allowed) {
            throw new AccessDeniedException(
                    "Admin authority and role are required"
            );
        }
    }

    private boolean hasAuthority(
            Authentication authentication,
            String expectedAuthority
    ) {
        return authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(expectedAuthority::equals);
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