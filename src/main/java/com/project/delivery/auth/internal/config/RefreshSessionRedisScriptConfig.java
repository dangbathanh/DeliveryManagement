package com.project.delivery.auth.internal.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;

@Configuration(proxyBeanMethods = false)
public class RefreshSessionRedisScriptConfig {

    @Bean
    public DefaultRedisScript<Long> revokeRefreshSessionFamilyRedisScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();

        script.setLocation(
                new ClassPathResource(
                        "redis/scripts/auth/revoke-session-family.lua"
                )
        );
        script.setResultType(Long.class);

        return script;
    }
}
