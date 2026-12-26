package com.project.delivery.realtime.internal.config;

import com.project.delivery.core.config.AppProperties;
import com.project.delivery.realtime.internal.security.RealtimeStompChannelInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class RealtimeWebSocketConfig
        implements WebSocketMessageBrokerConfigurer {

    private static final long HEARTBEAT_MILLIS = 10_000;

    private final AppProperties appProperties;
    private final RealtimeStompChannelInterceptor
            stompChannelInterceptor;

    private TaskScheduler messageBrokerTaskScheduler;

    @Autowired
    public void setMessageBrokerTaskScheduler(
            @Lazy
            @Qualifier("messageBrokerTaskScheduler")
            TaskScheduler messageBrokerTaskScheduler
    ) {
        this.messageBrokerTaskScheduler = messageBrokerTaskScheduler;
    }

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
    }

    @Override
    public void configureMessageBroker(
            MessageBrokerRegistry registry
    ) {
        registry.enableSimpleBroker(
                        "/queue",
                        "/topic"
                )
                .setTaskScheduler(messageBrokerTaskScheduler)
                .setHeartbeatValue(new long[]{
                        HEARTBEAT_MILLIS,
                        HEARTBEAT_MILLIS
                });
        registry.setUserDestinationPrefix("/user");
        registry.setApplicationDestinationPrefixes("/app");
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