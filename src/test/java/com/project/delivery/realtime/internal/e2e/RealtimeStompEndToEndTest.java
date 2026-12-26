package com.project.delivery.realtime.internal.e2e;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.RealtimeEventType;
import com.project.delivery.core.constant.RealtimeResourceType;
import com.project.delivery.core.security.JwtTokenGenerator;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.realtime.api.dto.response.DeliveryTrackingRealtimeResponse;
import com.project.delivery.realtime.api.dto.response.RealtimeUpdateResponse;
import com.project.delivery.realtime.internal.constant.RealtimeRedisChannels;
import com.project.delivery.realtime.internal.model.DeliveryTrackingBroadcast;
import com.project.delivery.realtime.internal.model.RealtimeRecipientKey;
import com.project.delivery.realtime.internal.model.RealtimeUserBroadcast;
import com.project.delivery.realtime.internal.service.DeliveryTrackingRealtimeDispatchService;
import com.project.delivery.realtime.internal.service.RealtimeDispatchService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.utility.DockerImageName;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RealtimeStompEndToEndTest {

    private static final String REDIS_PASSWORD = "test-redis-password";
    private static final Long CUSTOMER_ID = 42L;
    private static final Long OTHER_CUSTOMER_ID = 43L;
    private static final Long ADMIN_ID = 1L;
    private static final Long PROBE_ORDER_ID = 0L;

    @Container
    @ServiceConnection
    static final MariaDBContainer MARIA_DB = new MariaDBContainer("mariadb:11.8");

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
    }

    @Autowired private RedisService redisService;
    @Autowired private JwtTokenGenerator jwtTokenGenerator;

    @Value("${local.server.port}")
    private int port;

    @Value("${server.servlet.context-path}")
    private String contextPath;

    private final List<StompSession> sessions = new ArrayList<>();
    private WebSocketStompClient stompClient;

    @BeforeEach
    void startClient() {
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new JacksonJsonMessageConverter());
        stompClient.start();
    }

    @AfterEach
    void stopClient() {
        sessions.stream()
                .filter(StompSession::isConnected)
                .forEach(StompSession::disconnect);
        stompClient.stop();
    }

    @Test
    void customerUpdate_reachesOnlyThatCustomer() throws Exception {
        Inbox<RealtimeUpdateResponse> customer = subscribeToOwnUpdates(CUSTOMER_ID);
        Inbox<RealtimeUpdateResponse> otherCustomer = subscribeToOwnUpdates(OTHER_CUSTOMER_ID);
        RealtimeUpdateResponse customerMessage = update(1L);
        RealtimeUpdateResponse otherCustomerMessage = update(2L);

        publishToCustomer(CUSTOMER_ID, customerMessage);
        publishToCustomer(OTHER_CUSTOMER_ID, otherCustomerMessage);

        assertEquals(customerMessage, customer.next());
        assertEquals(otherCustomerMessage, otherCustomer.next());
    }

    @Test
    void tracking_reachesTheCustomer() throws Exception {
        Client client = connect(CUSTOMER_ID, AccountType.CUSTOMER, Set.of());
        Inbox<DeliveryTrackingRealtimeResponse> inbox = subscribe(
                client,
                DeliveryTrackingRealtimeDispatchService.CLIENT_DESTINATION,
                DeliveryTrackingRealtimeResponse.class,
                DeliveryTrackingRealtimeResponse::orderId,
                () -> publishTracking(tracking(PROBE_ORDER_ID)));
        DeliveryTrackingRealtimeResponse message = tracking(1L);

        publishTracking(message);

        assertEquals(message, inbox.next());
    }

    @Test
    void adminUpdate_reachesTheAdmin() throws Exception {
        Client client = connect(ADMIN_ID, AccountType.ADMIN, Set.of("ADMIN"));
        Inbox<RealtimeUpdateResponse> inbox = subscribe(
                client,
                RealtimeDispatchService.ADMIN_DESTINATION,
                RealtimeUpdateResponse.class,
                RealtimeUpdateResponse::orderId,
                () -> redisService.publish(RealtimeRedisChannels.ADMIN_UPDATE, update(PROBE_ORDER_ID)));
        RealtimeUpdateResponse message = update(1L);

        redisService.publish(RealtimeRedisChannels.ADMIN_UPDATE, message);

        assertEquals(message, inbox.next());
    }

    @Test
    void customerSubscribingToAdminTopic_isRefused() throws Exception {
        Client client = connect(CUSTOMER_ID, AccountType.CUSTOMER, Set.of());
        subscribeToOwnUpdates(client, CUSTOMER_ID);

        client.session().subscribe(
                RealtimeDispatchService.ADMIN_DESTINATION,
                new Inbox<>(RealtimeUpdateResponse.class, RealtimeUpdateResponse::orderId));

        client.refused().get(5, TimeUnit.SECONDS);
    }

    private Client connect(
            Long subjectId,
            AccountType accountType,
            Set<String> roles
    ) throws Exception {
        String token = jwtTokenGenerator.generateAccessToken(
                subjectId, accountType, roles, UUID.randomUUID(), Instant.now());
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        RefusalHandler refusalHandler = new RefusalHandler();

        StompSession session = stompClient.connectAsync(
                "ws://localhost:" + port + contextPath + "/ws",
                new WebSocketHttpHeaders(),
                connectHeaders,
                refusalHandler
        ).get(10, TimeUnit.SECONDS);
        sessions.add(session);

        return new Client(session, refusalHandler.refused);
    }

    private Inbox<RealtimeUpdateResponse> subscribeToOwnUpdates(Long customerId) throws Exception {
        return subscribeToOwnUpdates(connect(customerId, AccountType.CUSTOMER, Set.of()), customerId);
    }

    private Inbox<RealtimeUpdateResponse> subscribeToOwnUpdates(Client client, Long customerId) {
        return subscribe(
                client,
                RealtimeDispatchService.CLIENT_USER_DESTINATION,
                RealtimeUpdateResponse.class,
                RealtimeUpdateResponse::orderId,
                () -> publishToCustomer(customerId, update(PROBE_ORDER_ID)));
    }

    private <T> Inbox<T> subscribe(
            Client client,
            String destination,
            Class<T> payloadType,
            Function<T, Long> orderIdOf,
            Runnable publishProbe
    ) {
        Inbox<T> inbox = new Inbox<>(payloadType, orderIdOf);
        client.session().subscribe(destination, inbox);

        await("subscription to " + destination)
                .atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(200))
                .until(() -> {
                    publishProbe.run();
                    return inbox.probeReceived.await(100, TimeUnit.MILLISECONDS);
                });

        return inbox;
    }

    private void publishToCustomer(Long customerId, RealtimeUpdateResponse message) {
        redisService.publish(
                RealtimeRedisChannels.USER_UPDATE,
                new RealtimeUserBroadcast(
                        RealtimeRecipientKey.of(AccountType.CUSTOMER, customerId),
                        message));
    }

    private void publishTracking(DeliveryTrackingRealtimeResponse message) {
        redisService.publish(
                RealtimeRedisChannels.TRACKING,
                new DeliveryTrackingBroadcast(CUSTOMER_ID, message));
    }

    private static RealtimeUpdateResponse update(Long orderId) {
        return new RealtimeUpdateResponse(
                UUID.randomUUID(), RealtimeResourceType.ORDER, RealtimeEventType.ORDER_ASSIGNED,
                orderId, null, null, null, Instant.now());
    }

    private static DeliveryTrackingRealtimeResponse tracking(Long orderId) {
        Instant now = Instant.now();
        return new DeliveryTrackingRealtimeResponse(
                UUID.randomUUID(), orderId, 2L,
                new BigDecimal("10.5"), new BigDecimal("106.5"), new BigDecimal("5.0"),
                now, now, now.plusSeconds(45));
    }

    private record Client(StompSession session, CompletableFuture<Void> refused) {
    }

    private static final class RefusalHandler extends StompSessionHandlerAdapter {

        private final CompletableFuture<Void> refused = new CompletableFuture<>();

        @Override
        public void handleFrame(StompHeaders headers, Object payload) {
            refused.complete(null);
        }

        @Override
        public void handleException(
                StompSession session,
                StompCommand command,
                StompHeaders headers,
                byte[] payload,
                Throwable exception
        ) {
            refused.completeExceptionally(exception);
        }

        @Override
        public void handleTransportError(StompSession session, Throwable exception) {
            refused.complete(null);
        }
    }

    private static final class Inbox<T> implements StompFrameHandler {

        private final BlockingQueue<T> messages = new LinkedBlockingQueue<>();
        private final CountDownLatch probeReceived = new CountDownLatch(1);
        private final Class<T> payloadType;
        private final Function<T, Long> orderIdOf;

        private Inbox(Class<T> payloadType, Function<T, Long> orderIdOf) {
            this.payloadType = payloadType;
            this.orderIdOf = orderIdOf;
        }

        @Override
        public Type getPayloadType(StompHeaders headers) {
            return payloadType;
        }

        @Override
        public void handleFrame(StompHeaders headers, Object payload) {
            T message = payloadType.cast(payload);

            if (PROBE_ORDER_ID.equals(orderIdOf.apply(message))) {
                probeReceived.countDown();
                return;
            }

            messages.add(message);
        }

        private T next() throws InterruptedException {
            return messages.poll(5, TimeUnit.SECONDS);
        }
    }
}
