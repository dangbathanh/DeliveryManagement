package com.project.delivery.realtime.internal.listener;

import com.project.delivery.core.config.JacksonConfig;
import com.project.delivery.core.config.RedisConfig;
import com.project.delivery.core.config.RedisListenerConfig;
import com.project.delivery.core.config.RedisScriptConfig;
import com.project.delivery.core.constant.RealtimeEventType;
import com.project.delivery.core.constant.RealtimeResourceType;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.realtime.api.dto.response.DeliveryTrackingRealtimeResponse;
import com.project.delivery.realtime.api.dto.response.RealtimeUpdateResponse;
import com.project.delivery.realtime.internal.constant.RealtimeRedisChannels;
import com.project.delivery.realtime.internal.service.DeliveryTrackingRealtimeDispatchService;
import com.project.delivery.realtime.internal.service.RealtimeDispatchService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Testcontainers
class RealtimeBroadcastIntegrationTest {

    private static final String REDIS_PASSWORD = "test-password";
    private static final Long CUSTOMER_ID = 42L;
    private static final Long SHIPPER_ID = 7L;
    private static final int MESSAGE_COUNT = 200;

    @SuppressWarnings("resource")
    @Container
    static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine"))
                    .withExposedPorts(6379)
                    .withCommand("redis-server", "--requirepass", REDIS_PASSWORD);

    private static ConfigurableApplicationContext firstInstance;
    private static ConfigurableApplicationContext secondInstance;

    @BeforeAll
    static void startInstances() {
        firstInstance = startInstance();
        secondInstance = startInstance();
    }

    @AfterAll
    static void stopInstances() {
        if (secondInstance != null) {
            secondInstance.close();
        }
        if (firstInstance != null) {
            firstInstance.close();
        }
    }

    @BeforeEach
    void clearReceivedMessages() {
        instances().forEach(instance -> outbox(instance).messages.clear());
    }

    @Test
    void userUpdate_reachesEveryInstanceExactlyOnce() throws InterruptedException {
        RealtimeUpdateResponse customerMessage = update(1L);
        RealtimeUpdateResponse shipperMessage = update(2L);
        RealtimeUpdateResponse lastMessage = update(3L);
        RealtimeDispatchService dispatchService = firstInstance.getBean(RealtimeDispatchService.class);

        dispatchService.sendToCustomer(CUSTOMER_ID, customerMessage);
        dispatchService.sendToShipper(SHIPPER_ID, shipperMessage);
        dispatchService.sendToAdmin(lastMessage);

        List<Delivery> expected = List.of(
                new Delivery("/user/CUSTOMER:42/queue/realtime", customerMessage),
                new Delivery("/user/SHIPPER:7/queue/realtime", shipperMessage),
                new Delivery("/topic/admin/operations", lastMessage));

        for (ConfigurableApplicationContext instance : instances()) {
            assertEquals(expected, receive(instance, expected.size()));
        }
    }

    @Test
    void tracking_reachesEveryInstanceWithUnchangedPayload() throws InterruptedException {
        Instant now = Instant.now();
        DeliveryTrackingRealtimeResponse message = new DeliveryTrackingRealtimeResponse(
                UUID.randomUUID(), 1L, 2L,
                new BigDecimal("10.50000000"), new BigDecimal("106.50000000"), new BigDecimal("5.0"),
                now, now, now.plusSeconds(45));

        secondInstance.getBean(DeliveryTrackingRealtimeDispatchService.class)
                .sendToCustomer(CUSTOMER_ID, message);

        List<Delivery> expected = List.of(
                new Delivery("/user/CUSTOMER:42/queue/delivery-tracking", message));

        for (ConfigurableApplicationContext instance : instances()) {
            assertEquals(expected, receive(instance, expected.size()));
        }
    }

    @Test
    void consecutiveMessages_keepTheirOrder() throws InterruptedException {
        RealtimeDispatchService dispatchService = firstInstance.getBean(RealtimeDispatchService.class);
        List<Long> expected = LongStream.rangeClosed(1, MESSAGE_COUNT).boxed().toList();

        expected.forEach(orderId -> dispatchService.sendToCustomer(CUSTOMER_ID, update(orderId)));

        for (ConfigurableApplicationContext instance : instances()) {
            List<Long> received = receive(instance, MESSAGE_COUNT).stream()
                    .map(delivery -> ((RealtimeUpdateResponse) delivery.payload()).orderId())
                    .toList();

            assertEquals(expected, received);
        }
    }

    @Test
    void malformedMessage_doesNotStopTheListener() throws InterruptedException {
        RealtimeUpdateResponse validMessage = update(1L);

        firstInstance.getBean(StringRedisTemplate.class)
                .convertAndSend(RealtimeRedisChannels.ADMIN_UPDATE, "{invalid");
        firstInstance.getBean(RealtimeDispatchService.class).sendToAdmin(validMessage);

        List<Delivery> expected = List.of(new Delivery("/topic/admin/operations", validMessage));

        for (ConfigurableApplicationContext instance : instances()) {
            assertEquals(expected, receive(instance, expected.size()));
        }
    }

    private static ConfigurableApplicationContext startInstance() {
        return new SpringApplicationBuilder(InstanceConfig.class)
                .web(WebApplicationType.NONE)
                .properties(
                        "spring.config.name=realtime-broadcast-test",
                        "spring.data.redis.host=" + REDIS.getHost(),
                        "spring.data.redis.port=" + REDIS.getMappedPort(6379),
                        "spring.data.redis.password=" + REDIS_PASSWORD)
                .run();
    }

    private static List<ConfigurableApplicationContext> instances() {
        return List.of(firstInstance, secondInstance);
    }

    private static RecordingChannel outbox(ConfigurableApplicationContext instance) {
        return instance.getBean(RecordingChannel.class);
    }

    private static List<Delivery> receive(
            ConfigurableApplicationContext instance,
            int count
    ) throws InterruptedException {
        BlockingQueue<Message<?>> messages = outbox(instance).messages;
        List<Delivery> received = new ArrayList<>();

        for (int index = 0; index < count; index++) {
            Message<?> message = messages.poll(5, TimeUnit.SECONDS);
            assertNotNull(message, "expected " + count + " messages but received " + index);
            received.add(new Delivery(
                    SimpMessageHeaderAccessor.getDestination(message.getHeaders()),
                    message.getPayload()));
        }

        return received;
    }

    private static RealtimeUpdateResponse update(Long orderId) {
        return new RealtimeUpdateResponse(
                UUID.randomUUID(), RealtimeResourceType.ORDER, RealtimeEventType.ORDER_ASSIGNED,
                orderId, null, null, null, Instant.now());
    }

    private record Delivery(String destination, Object payload) {
    }

    static class RecordingChannel implements MessageChannel {

        private final BlockingQueue<Message<?>> messages = new LinkedBlockingQueue<>();

        @Override
        public boolean send(Message<?> message, long timeout) {
            return messages.add(message);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ImportAutoConfiguration({DataRedisAutoConfiguration.class, JacksonAutoConfiguration.class})
    @Import({
            RedisConfig.class,
            RedisListenerConfig.class,
            RedisScriptConfig.class,
            JacksonConfig.class,
            RealtimeBroadcastListener.class,
            RealtimeDispatchService.class,
            DeliveryTrackingRealtimeDispatchService.class
    })
    @ComponentScan(
            basePackageClasses = RedisService.class,
            useDefaultFilters = false,
            includeFilters = @ComponentScan.Filter(
                    type = FilterType.REGEX,
                    pattern = ".*\\.Redis(Service|JsonCodec)"
            )
    )
    static class InstanceConfig {

        @Bean
        RecordingChannel recordingChannel() {
            return new RecordingChannel();
        }

        @Bean
        SimpMessagingTemplate simpMessagingTemplate(RecordingChannel recordingChannel) {
            return new SimpMessagingTemplate(recordingChannel);
        }
    }
}
