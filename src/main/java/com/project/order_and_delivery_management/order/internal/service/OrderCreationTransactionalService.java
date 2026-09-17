package com.project.order_and_delivery_management.order.internal.service;

import com.project.order_and_delivery_management.cod.api.dto.request.InitCodReceivableCommand;
import com.project.order_and_delivery_management.cod.api.service.CodReceivableService;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ShippingFeePaymentMethod;
import com.project.order_and_delivery_management.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.order_and_delivery_management.order.api.dto.response.OrderResponse;
import com.project.order_and_delivery_management.order.api.event.OrderCreatedEvent;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.mapper.OrderMapper;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingQuote;
import com.project.order_and_delivery_management.routing.api.dto.RouteCalculationResult;
import com.project.order_and_delivery_management.user.api.dto.response.CustomerOrderCreationContext;
import com.project.order_and_delivery_management.voucher.api.dto.request.RedeemVoucherRequest;
import com.project.order_and_delivery_management.voucher.api.dto.response.VoucherRedemptionResult;
import com.project.order_and_delivery_management.voucher.api.service.VoucherRedemptionService;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCreationTransactionalService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final VoucherRedemptionService
            voucherRedemptionService;
    private final CodReceivableService codReceivableService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public OrderResponse create(
            CreateCustomerOrderRequest request,
            CustomerOrderCreationContext context,
            RouteCalculationResult route,
            ShippingQuote quote,
            Long receiverCustomerId
    ) {
        String provisionalCode =
                BaseConstant.ORDER_PROVISIONAL_CODE_PREFIX
                        + UUID.randomUUID();

        Order order = orderMapper.toEntity(
                provisionalCode,
                request,
                context,
                route,
                quote,
                receiverCustomerId
        );

        order = orderRepository.saveAndFlush(order);

        String displayCode = BaseConstant.ORDER_CODE_PREFIX
                + String.format(
                Locale.ROOT,
                "%0" + BaseConstant.ORDER_CODE_DIGITS + "d",
                order.getId()
        );

        order.assignDisplayCode(displayCode);

        applyVoucherIfRequested(
                order,
                request,
                context,
                quote
        );

        prepareOnlineShippingFeePayment(order);
        initCodReceivable(order);

        orderRepository.flush();

        eventPublisher.publishEvent(
                new OrderCreatedEvent(
                        order.getId(),
                        order.getOrderCode(),
                        order.getCustomerId(),
                        order.getReceiverCustomerId(),
                        Instant.now()
                )
        );

        log.info(
                "Customer order created customerId={} orderId={} orderCode={} distanceMeters={} durationSeconds={} rateCardVersion={} grossShippingFee={} voucherCode={} discountAmount={} payableShippingFee={}",
                context.customerId(),
                order.getId(),
                order.getOrderCode(),
                route.distanceMeters(),
                route.durationSeconds(),
                quote.rateCardVersion(),
                quote.grossShippingFee(),
                order.getVoucherCode(),
                order.getShippingDiscountAmount(),
                order.getPayableShippingFee()
        );

        return orderMapper.toResponse(order);
    }

    private void applyVoucherIfRequested(
            Order order,
            CreateCustomerOrderRequest request,
            CustomerOrderCreationContext context,
            ShippingQuote quote
    ) {
        if (request.voucherCode() == null
                || request.voucherCode().isBlank()) {
            return;
        }

        VoucherRedemptionResult redemption =
                voucherRedemptionService.redeem(
                        new RedeemVoucherRequest(
                                context.customerId(),
                                order.getId(),
                                request.voucherCode(),
                                quote.grossShippingFee()
                        )
                );

        order.applyVoucherDiscount(
                redemption.voucherId(),
                redemption.voucherCode(),
                redemption.discountType(),
                redemption.discountValue(),
                redemption.maximumDiscountAmount(),
                redemption.minimumGrossShippingFee(),
                redemption.discountAmount(),
                redemption.payableShippingFee()
        );
    }

    private void prepareOnlineShippingFeePayment(Order order) {
        if (order.getShippingFeePaymentMethod()
                != ShippingFeePaymentMethod.ONLINE) {
            return;
        }

        if (order.getPayableShippingFee() == null) {
            throw new IllegalStateException(
                    "ONLINE shipping fee snapshot is incomplete"
            );
        }

        long shippingFeeAmount = order.getPayableShippingFee();

        /*
         * Voucher giảm hết phí: không cần Payment, Order giữ CREATED.
         */
        if (shippingFeeAmount == 0) {
            return;
        }

        if (shippingFeeAmount
                < BaseConstant.ONLINE_PAYMENT_MIN_AMOUNT_VND
                || shippingFeeAmount
                > BaseConstant.ONLINE_PAYMENT_MAX_AMOUNT_VND) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    ErrorCode.ORDER_ONLINE_PAYMENT_AMOUNT_OUT_OF_RANGE,
                    BaseConstant.ONLINE_PAYMENT_MIN_AMOUNT_VND,
                    BaseConstant.ONLINE_PAYMENT_MAX_AMOUNT_VND
            );
        }

        order.requireOnlineShippingFeePayment();
    }

    private void initCodReceivable(Order order) {
        if (order.getPricingCurrency() == null) {
            throw new IllegalStateException(
                    "Order pricing currency snapshot is incomplete"
            );
        }

        codReceivableService.initForOrder(
                new InitCodReceivableCommand(
                        order.getId(),
                        order.getCustomerId(),
                        order.getReceiverCustomerId(),
                        order.calculateExpectedAdvanceAmount(),
                        order.calculateExpectedSenderCollectionAmount(),
                        order.calculateExpectedReceiverCollectionAmount(),
                        order.getPricingCurrency()
                )
        );
    }

}