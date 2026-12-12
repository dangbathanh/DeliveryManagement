package com.project.delivery.core.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringJUnitConfig(RedisTimeoutIntegrationTest.TestConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RedisTimeoutIntegrationTest {

    private static final String REDIS_PASSWORD = "test-password";

    @SuppressWarnings("resource")
    @Container
    static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine"))
                    .withExposedPorts(6379)
                    .withCommand("redis-server", "--requirepass", REDIS_PASSWORD);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> REDIS_PASSWORD);
        registry.add("spring.data.redis.timeout", () -> "500ms");
    }

    @Autowired private StringRedisTemplate redisTemplate;

    @Test
    void hangingRedis_failsFastWithQueryTimeout() {
        redisTemplate.opsForValue().set("timeout-test", "ok");
        assertEquals("ok", redisTemplate.opsForValue().get("timeout-test"));

        String containerId = REDIS.getContainerId();
        REDIS.getDockerClient().pauseContainerCmd(containerId).exec();

        try {
            long startedAt = System.nanoTime();

            assertThrows(QueryTimeoutException.class,
                    () -> redisTemplate.opsForValue().get("timeout-test"));

            Duration elapsed = Duration.ofNanos(System.nanoTime() - startedAt);
            assertTrue(elapsed.compareTo(Duration.ofSeconds(5)) < 0,
                    "command must fail near the configured timeout, took " + elapsed);
        } finally {
            REDIS.getDockerClient().unpauseContainerCmd(containerId).exec();
        }
    }

    @Configuration(proxyBeanMethods = false)
    @Import(RedisConfig.class)
    static class TestConfig {

        @Bean
        StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
            StringRedisTemplate template = new StringRedisTemplate();
            template.setConnectionFactory(connectionFactory);
            template.afterPropertiesSet();
            return template;
        }
    }
}
