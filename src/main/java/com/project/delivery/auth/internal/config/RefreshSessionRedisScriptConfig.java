package com.project.delivery.auth.internal.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class RefreshSessionRedisScriptConfig {

    @Bean
    @SuppressWarnings({"rawtypes", "unchecked"})
    public DefaultRedisScript<List> createRefreshSessionRedisScript() {
        DefaultRedisScript<List> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("redis/scripts/auth/create-refresh-session.lua"));
        script.setResultType(List.class);
        return script;
    }

    @Bean
    public DefaultRedisScript<Long> compareAndSetRefreshSessionRedisScript() {
        return longScript("redis/scripts/auth/compare-and-set-refresh-session.lua");
    }

    @Bean
    public DefaultRedisScript<Long> deleteRefreshSessionRedisScript() {
        return longScript("redis/scripts/auth/delete-refresh-session.lua");
    }

    @Bean
    public DefaultRedisScript<Long> revokeAllRefreshSessionsRedisScript() {
        return longScript("redis/scripts/auth/revoke-all-refresh-sessions.lua");
    }

    private static DefaultRedisScript<Long> longScript(String location) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(location));
        script.setResultType(Long.class);
        return script;
    }
}
