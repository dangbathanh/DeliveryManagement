package com.project.order_and_delivery_management.core.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;

@Configuration(proxyBeanMethods = false)
public class RedisScriptConfig {

    @Bean
    public DefaultRedisScript<Long> compareAndSetRedisScript() {
        return longScript(
                "redis/scripts/compare-and-set.lua"
        );
    }

    @Bean
    public DefaultRedisScript<Long> compareAndSetKeepTtlRedisScript() {
        return longScript(
                "redis/scripts/compare-and-set-keep-ttl.lua"
        );
    }

    @Bean
    public DefaultRedisScript<Long> compareAndDeleteRedisScript() {
        return longScript(
                "redis/scripts/compare-and-delete.lua"
        );
    }

    private DefaultRedisScript<Long> longScript(String location) {
        DefaultRedisScript<Long> script =
                new DefaultRedisScript<>();

        script.setLocation(new ClassPathResource(location));
        script.setResultType(Long.class);

        return script;
    }
}