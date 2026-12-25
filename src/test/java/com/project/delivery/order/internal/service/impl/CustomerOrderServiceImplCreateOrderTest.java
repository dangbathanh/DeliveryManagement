package com.project.delivery.order.internal.service.impl;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.GoodsType;
import com.project.delivery.core.constant.GoodsWeightTier;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.delivery.order.api.dto.request.OrderAddressRequest;
import com.project.delivery.order.api.dto.request.OrderGoodsRequest;
import com.project.delivery.order.api.dto.request.OrderShippingFeeRequest;
import com.project.delivery.order.api.dto.response.OrderResponse;
import com.project.delivery.order.internal.entity.Order;
import com.project.delivery.order.internal.mapper.OrderMapper;
import com.project.delivery.order.internal.repository.OrderRepository;
import com.project.delivery.order.internal.service.OrderCodeGenerator;
import com.project.delivery.order.internal.service.OrderCreationTransactionalService;
import com.project.delivery.order.internal.service.OrderMatchingViewResolver;
import com.project.delivery.order.internal.service.OrderRequestFingerprint;
import com.project.delivery.pricing.api.dto.response.ShippingQuote;
import com.project.delivery.pricing.api.service.ShippingPricingService;
import com.project.delivery.routing.api.dto.RouteCalculationResult;
import com.project.delivery.routing.api.service.RouteCalculationService;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerOrderServiceImplCreateOrderTest {

    private static final Long CUSTOMER_ID = 1L;
    private static final String KEY = "key-1";
    private static final String HASH = "a".repeat(64);
    private static final CreateCustomerOrderRequest REQUEST = request();

    @Mock private RouteCalculationService routeCalculationService;
    @Mock private OrderCreationTransactionalService transactionalService;
    @Mock private ShippingPricingService shippingPricingService;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderMatchingViewResolver matchingViewResolver;
    @Mock private OrderMapper orderMapper;
    @Mock private OrderCodeGenerator orderCodeGenerator;
    @Mock private OrderRequestFingerprint requestFingerprint;
    @Mock private OrderResponse response;
    @Mock private ShippingQuote quote;
    @InjectMocks private CustomerOrderServiceImpl service;

    @Test
    void retriesWithNewCodeWhenOrderCodeCollides() {
        stubPricing();
        when(orderCodeGenerator.generate()).thenReturn("CODE-1", "CODE-2");
        when(createWith("CODE-1")).thenThrow(violation(BaseConstant.ORDER_CODE_UNIQUE_CONSTRAINT));
        when(createWith("CODE-2")).thenReturn(response);

        assertSame(response, service.createOrder(CUSTOMER_ID, KEY, REQUEST));

        verify(transactionalService, times(2)).create(
                anyString(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void stopsAfterMaxOrderCodeAttempts() {
        stubPricing();
        when(orderCodeGenerator.generate()).thenReturn("CODE-1", "CODE-2", "CODE-3");
        when(transactionalService.create(anyString(), any(), any(), any(), any(), any(), any()))
                .thenThrow(violation(BaseConstant.ORDER_CODE_UNIQUE_CONSTRAINT));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.createOrder(CUSTOMER_ID, KEY, REQUEST)
        );

        verify(transactionalService, times(BaseConstant.ORDER_CODE_MAX_ATTEMPTS)).create(
                anyString(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void doesNotRetryOtherConstraintViolations() {
        stubPricing();
        when(orderCodeGenerator.generate()).thenReturn("CODE-1");
        when(createWith("CODE-1")).thenThrow(violation("fk_orders_customer"));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.createOrder(CUSTOMER_ID, KEY, REQUEST)
        );

        verify(transactionalService, times(1)).create(
                anyString(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void replaysExistingOrderForSameKeyAndPayload() {
        when(requestFingerprint.hash(REQUEST)).thenReturn(HASH);
        Order existing = Order.builder().requestHash(HASH).build();
        when(orderRepository.findByCustomerIdAndIdempotencyKey(CUSTOMER_ID, KEY))
                .thenReturn(Optional.of(existing));
        when(orderMapper.toResponse(eq(existing), any())).thenReturn(response);

        assertSame(response, service.createOrder(CUSTOMER_ID, "  " + KEY + "  ", REQUEST));

        verifyNoInteractions(routeCalculationService, shippingPricingService, transactionalService);
    }

    @Test
    void rejectsSameKeyWithDifferentPayload() {
        when(requestFingerprint.hash(REQUEST)).thenReturn(HASH);
        when(orderRepository.findByCustomerIdAndIdempotencyKey(CUSTOMER_ID, KEY))
                .thenReturn(Optional.of(Order.builder().requestHash("b".repeat(64)).build()));

        var error = assertThrows(
                BusinessException.class,
                () -> service.createOrder(CUSTOMER_ID, KEY, REQUEST)
        );

        assertEquals(ErrorCode.ORDER_IDEMPOTENCY_KEY_REUSED, error.getCode());
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, error.getHttpStatus());
        verifyNoInteractions(transactionalService);
    }

    @Test
    void rejectsBlankOrTooLongKey() {
        String tooLong = "k".repeat(BaseConstant.ORDER_IDEMPOTENCY_KEY_MAX_LENGTH + 1);

        for (String key : new String[]{null, "", "   ", tooLong}) {
            var error = assertThrows(
                    BusinessException.class,
                    () -> service.createOrder(CUSTOMER_ID, key, REQUEST)
            );

            assertEquals(ErrorCode.ORDER_IDEMPOTENCY_KEY_INVALID, error.getCode());
        }

        verifyNoInteractions(orderRepository, transactionalService);
    }

    @Test
    void concurrentDuplicateKeyReturnsWinningOrder() {
        stubPricing();
        Order winner = Order.builder().requestHash(HASH).build();
        when(orderRepository.findByCustomerIdAndIdempotencyKey(CUSTOMER_ID, KEY))
                .thenReturn(Optional.empty(), Optional.of(winner));
        when(orderCodeGenerator.generate()).thenReturn("CODE-1");
        when(createWith("CODE-1"))
                .thenThrow(violation(BaseConstant.ORDER_IDEMPOTENCY_UNIQUE_CONSTRAINT));
        when(orderMapper.toResponse(eq(winner), any())).thenReturn(response);

        assertSame(response, service.createOrder(CUSTOMER_ID, KEY, REQUEST));

        verify(transactionalService, times(1)).create(
                anyString(), any(), any(), any(), any(), any(), any());
    }

    private void stubPricing() {
        when(requestFingerprint.hash(REQUEST)).thenReturn(HASH);
        when(routeCalculationService.calculate(any()))
                .thenReturn(new RouteCalculationResult(1_500L, 300L));
        when(shippingPricingService.calculate(any())).thenReturn(quote);
    }

    private OrderResponse createWith(String orderCode) {
        return transactionalService.create(
                eq(orderCode),
                eq(CUSTOMER_ID),
                eq(KEY),
                eq(HASH),
                eq(REQUEST),
                any(),
                any()
        );
    }

    private static DataIntegrityViolationException violation(String constraintName) {
        return new DataIntegrityViolationException(
                "could not execute statement",
                new ConstraintViolationException(
                        "Duplicate entry",
                        new SQLException("Duplicate entry"),
                        constraintName
                )
        );
    }

    private static CreateCustomerOrderRequest request() {
        return new CreateCustomerOrderRequest(
                DeliveryServiceType.MOTORBIKE,
                new OrderAddressRequest(
                        "Sender",
                        "0900000001",
                        "1 Le Loi",
                        new BigDecimal("10.77689000"),
                        new BigDecimal("106.70081000")
                ),
                new OrderAddressRequest(
                        "Receiver",
                        "0900000002",
                        "2 Nguyen Hue",
                        new BigDecimal("10.77400000"),
                        new BigDecimal("106.70380000")
                ),
                new OrderGoodsRequest(GoodsType.STANDARD, GoodsWeightTier.UP_TO_2_KG, 0L, null),
                0L,
                new OrderShippingFeeRequest(ShippingFeePayer.SENDER, ShippingFeePaymentMethod.CASH),
                null,
                null
        );
    }
}
