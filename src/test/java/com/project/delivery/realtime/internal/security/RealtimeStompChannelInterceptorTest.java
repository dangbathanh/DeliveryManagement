package com.project.delivery.realtime.internal.security;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.security.KeycloakAuthenticationManager;
import com.project.delivery.realtime.internal.service.RealtimeDispatchService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RealtimeStompChannelInterceptorTest {

    @Mock
    private KeycloakAuthenticationManager keycloakAuthenticationManager;

    @Mock
    private MessageChannel channel;

    @InjectMocks
    private RealtimeStompChannelInterceptor interceptor;

    @Test
    void connect_whenTokenIsValid_validatesTokenAndForwardsMessage() {
        when(keycloakAuthenticationManager.authenticate(any(BearerTokenAuthenticationToken.class)))
                .thenReturn(authentication(AccountType.CUSTOMER));
        Message<byte[]> message = message(connect("Bearer token"));

        assertSame(message, interceptor.preSend(message, channel));

        ArgumentCaptor<BearerTokenAuthenticationToken> captor =
                ArgumentCaptor.forClass(BearerTokenAuthenticationToken.class);
        verify(keycloakAuthenticationManager).authenticate(captor.capture());
        assertEquals("token", captor.getValue().getToken());
    }

    @Test
    void connect_whenTokenIsRejected_throwsBadCredentials() {
        when(keycloakAuthenticationManager.authenticate(any(BearerTokenAuthenticationToken.class)))
                .thenThrow(new InvalidBearerTokenException("revoked"));

        assertRejected(BadCredentialsException.class, connect("Bearer token"));
    }

    @Test
    void connect_whenRevocationStateIsUnavailable_failsClosed() {
        when(keycloakAuthenticationManager.authenticate(any(BearerTokenAuthenticationToken.class)))
                .thenThrow(new AuthenticationServiceException("Redis is down"));

        assertRejected(AuthenticationServiceException.class, connect("Bearer token"));
    }

    @Test
    void connect_whenTokenIsMissing_throwsBadCredentials() {
        assertRejected(BadCredentialsException.class, connect(null));
        verifyNoInteractions(keycloakAuthenticationManager);
    }

    @Test
    void subscribe_whenCustomerUsesAdminDestination_isDenied() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination(RealtimeDispatchService.ADMIN_DESTINATION);
        accessor.setUser(authentication(AccountType.CUSTOMER));

        assertRejected(AccessDeniedException.class, accessor);
    }

    private void assertRejected(
            Class<? extends RuntimeException> expectedType,
            StompHeaderAccessor accessor
    ) {
        Message<byte[]> message = message(accessor);
        assertThrows(expectedType, () -> interceptor.preSend(message, channel));
    }

    private StompHeaderAccessor connect(String authorization) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        if (authorization != null) {
            accessor.setNativeHeader(HttpHeaders.AUTHORIZATION, authorization);
        }
        return accessor;
    }

    private Message<byte[]> message(StompHeaderAccessor accessor) {
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private Authentication authentication(AccountType accountType) {
        return new UsernamePasswordAuthenticationToken(
                new AppPrincipal(42L, accountType, Set.of()),
                null,
                AuthorityUtils.createAuthorityList(accountType.accountAuthority())
        );
    }
}
