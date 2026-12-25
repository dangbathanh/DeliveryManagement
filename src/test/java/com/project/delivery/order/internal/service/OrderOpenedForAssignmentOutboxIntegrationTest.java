package com.project.delivery.order.internal.service;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.KafkaTopics;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.delivery.order.api.dto.request.OrderAddressRequest;
import com.project.delivery.order.api.dto.request.OrderGoodsRequest;
import com.project.delivery.order.api.dto.request.OrderShippingFeeRequest;
import com.project.delivery.order.api.event.OrderOpenedForAssignmentEvent;
import com.project.delivery.order.internal.mapper.OrderMapperImpl;
import com.project.delivery.order.internal.repository.OrderRepository;
import com.project.delivery.order.internal.service.impl.OnlinePaymentOrderServiceImpl;
import com.project.delivery.outbox.internal.entity.OutboxEvent;
import com.project.delivery.outbox.internal.repository.OutboxEventRepository;
import com.project.delivery.outbox.internal.service.impl.OutboxEventWriterImpl;
import com.project.delivery.pricing.api.dto.response.ShippingQuote;
import com.project.delivery.routing.api.dto.RouteCalculationResult;
import com.project.delivery.voucher.api.service.VoucherRedemptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
@DataJpaTest(properties = "spring.datasource.hikari.connection-init-sql=SET FOREIGN_KEY_CHECKS=0")
@ActiveProfiles("test")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(JacksonAutoConfiguration.class)
@Import({
        OrderCreationTransactionalService.class,
        OnlinePaymentOrderServiceImpl.class,
        OrderOutboxPublisher.class,
        OrderMapperImpl.class,
        OutboxEventWriterImpl.class,
        OrderOpenedForAssignmentOutboxIntegrationTest.TestConfig.class
})
class OrderOpenedForAssignmentOutboxIntegrationTest {

    @Container
    @ServiceConnection
    static final MariaDBContainer MARIA_DB = new MariaDBContainer("mariadb:11.8");

    @Autowired
    private OrderCreationTransactionalService creationService;

    @Autowired
    private OnlinePaymentOrderServiceImpl onlinePaymentOrderService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private VoucherRedemptionService voucherRedemptionService;

    @MockitoBean
    private OrderCancellationTransactionalService cancellationService;

    @BeforeEach
    void cleanUp() {
        outboxEventRepository.deleteAllInBatch();
        orderRepository.deleteAllInBatch();
    }

    @Test
    void create_withCash_writesOneEvent() {
        Long orderId = create(ShippingFeePaymentMethod.CASH, 20_000L);

        assertSingleEvent(orderId);
    }

    @Test
    void create_withOnlineAndZeroFee_writesOneEvent() {
        Long orderId = create(ShippingFeePaymentMethod.ONLINE, 0L);

        assertSingleEvent(orderId);
    }

    @Test
    void confirmOnlinePayment_calledTwice_writesOneEventOnlyAfterPayment() {
        Long orderId = create(ShippingFeePaymentMethod.ONLINE, 20_000L);
        assertEquals(0, outboxEventRepository.count());

        confirmPayment(orderId);
        confirmPayment(orderId);

        assertSingleEvent(orderId);
    }

    @Test
    void confirmOnlinePayment_whenTransactionRollsBack_writesNoEvent() {
        Long orderId = create(ShippingFeePaymentMethod.ONLINE, 20_000L);

        transactionTemplate.executeWithoutResult(status -> {
            onlinePaymentOrderService.confirmOnlinePayment(orderId);
            outboxEventRepository.flush();
            status.setRollbackOnly();
        });

        assertEquals(0, outboxEventRepository.count());
    }

    @Test
    void create_whenRejected_writesNeitherOrderNorEvent() {
        assertThrows(BusinessException.class, () -> create(ShippingFeePaymentMethod.ONLINE, 1L));

        assertEquals(0, orderRepository.count());
        assertEquals(0, outboxEventRepository.count());
    }

    private void confirmPayment(Long orderId) {
        transactionTemplate.executeWithoutResult(status -> onlinePaymentOrderService.confirmOnlinePayment(orderId));
    }

    private void assertSingleEvent(Long orderId) {
        List<OutboxEvent> events = outboxEventRepository.findAll();
        assertEquals(1, events.size());

        OutboxEvent event = events.getFirst();
        assertEquals(KafkaTopics.ORDER_EVENTS, event.getTopic());
        assertEquals(orderId.toString(), event.getMessageKey());
        assertEquals(OrderOpenedForAssignmentEvent.EVENT_TYPE, event.getEventType());

        OrderOpenedForAssignmentEvent payload =
                objectMapper.readValue(event.getPayload(), OrderOpenedForAssignmentEvent.class);
        assertEquals(orderId, payload.orderId());
        assertNotNull(payload.occurredAt());
    }

    private Long create(ShippingFeePaymentMethod paymentMethod, long shippingFee) {
        String unique = UUID.randomUUID().toString();
        OrderAddressRequest address = new OrderAddressRequest(
                "Name", "0900000001", "1 Le Loi", new BigDecimal("10.77689000"), new BigDecimal("106.70081000"));
        CreateCustomerOrderRequest request = new CreateCustomerOrderRequest(
                DeliveryServiceType.MOTORBIKE, address, address,
                new OrderGoodsRequest(GoodsType.STANDARD, GoodsWeightTier.UP_TO_2_KG, 0L, null),
                0L, new OrderShippingFeeRequest(ShippingFeePayer.SENDER, paymentMethod), null, null);
        ShippingQuote quote = new ShippingQuote(
                1L, "CARD", 1L, "VND", shippingFee, 0L, 0L, 0L, shippingFee, 0L, 0, ShippingFeePayer.SENDER);

        creationService.create(unique, 1L, unique, "a".repeat(64), request, new RouteCalculationResult(1_500L, 300L), quote);

        return orderRepository.findAll().getFirst().getId();
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableJpaAuditing(auditorAwareRef = "testAuditor")
    static class TestConfig {

        @Bean
        AuditorAware<String> testAuditor() {
            return () -> Optional.of("SYSTEM");
        }
    }
}
