package com.project.order_and_delivery_management.realtime.internal.config;

import com.project.order_and_delivery_management.core.config.AppProperties;
import com.project.order_and_delivery_management.realtime.internal.security.RealtimeStompChannelInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class RealtimeWebSocketConfig
        implements WebSocketMessageBrokerConfigurer {

    private final AppProperties appProperties;
    private final RealtimeStompChannelInterceptor
            stompChannelInterceptor;

    @Override
    public void registerStompEndpoints(
            StompEndpointRegistry registry
    ) {
        String[] allowedOriginPatterns =
                appProperties.getCors()
                        .getAllowedOriginPatterns()
                        .toArray(new String[0]);

        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(
                        allowedOriginPatterns
                );

        /*
         * Không bật SockJS trong MVP.
         *
         * Native WebSocket đủ cho môi trường local và giữ
         * authentication flow đơn giản hơn. Chỉ thêm SockJS
         * khi frontend thực sự cần fallback transport.
         */
    }

    @Override
    public void configureMessageBroker(
            MessageBrokerRegistry registry
    ) {
        /*
         * Simple broker chỉ giữ subscription trong memory.
         * Restart application sẽ mất toàn bộ WebSocket session.
         */
        registry.enableSimpleBroker(
                "/queue",
                "/topic"
        );

        registry.setUserDestinationPrefix("/user");

        /*
         * Dành trước cho message gửi từ client vào application.
         * RT-WS-01 hiện chặn toàn bộ STOMP SEND.
         */
        registry.setApplicationDestinationPrefixes("/app");

        /*
         * Giữ thứ tự publish trong cùng outbound channel.
         * Không tạo ordering guarantee xuyên nhiều transaction.
         */
        registry.setPreservePublishOrder(true);
    }

    @Override
    public void configureClientInboundChannel(
            ChannelRegistration registration
    ) {
        registration.interceptors(
                stompChannelInterceptor
        );
    }
}