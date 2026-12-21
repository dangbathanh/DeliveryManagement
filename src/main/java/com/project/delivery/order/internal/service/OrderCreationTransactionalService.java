package com.project.delivery.order.internal.service;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import com.project.delivery.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.delivery.order.api.dto.response.OrderResponse;
import com.project.delivery.order.api.event.OrderCreatedEvent;
import com.project.delivery.order.internal.entity.Order;
import com.project.delivery.order.internal.mapper.OrderMapper;
import com.project.delivery.order.internal.repository.OrderRepository;
import com.project.delivery.pricing.api.dto.response.ShippingQuote;
import com.project.delivery.routing.api.dto.RouteCalculationResult;
import com.project.delivery.voucher.api.dto.request.RedeemVoucherRequest;
import com.project.delivery.voucher.api.dto.response.VoucherRedemptionResult;
import com.project.delivery.voucher.api.service.VoucherRedemptionService;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCreationTransactionalService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final VoucherRedemptionService
            voucherRedemptionService;
    private final ApplicationEventPublisher eventPublisher;
    private final OrderOutboxPublisher orderOutboxPublisher;

    @Transactional
    public OrderResponse create(
            String orderCode,
            Long customerId,
            String idempotencyKey,
            String requestHash,
            CreateCustomerOrderRequest request,
            RouteCalculationResult route,
            ShippingQuote quote
    ) {
        Order order = orderMapper.toEntity(
                orderCode,
                customerId,
                idempotencyKey,
                requestHash,
                request,
                route,
                quote
        );

        order = orderRepository.save(order);

        applyVoucherIfRequested(
                order,
                request,
                quote
        );

        prepareOnlineShippingFeePayment(order);

        orderRepository.flush();

        Instant occurredAt = Instant.now();

        eventPublisher.publishEvent(
                new OrderCreatedEvent(
                        order.getId(),
                        order.getOrderCode(),
                        order.getCustomerId(),
                        occurredAt
                )
        );

        if (order.getStatus() == OrderStatus.CREATED) {
            orderOutboxPublisher.publishOpenedForAssignment(order, occurredAt);
        }

        log.info(
                "Customer order created customerId={} orderId={} orderCode={} distanceMeters={} durationSeconds={} "
                        + "rateCardVersion={} grossShippingFee={} voucherCode={} discountAmount={} payableShippingFee={}",
                customerId,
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
            ShippingQuote quote
    ) {
        if (request.voucherCode() == null) {
            return;
        }

        VoucherRedemptionResult redemption =
                voucherRedemptionService.redeem(
                        new RedeemVoucherRequest(
                                order.getCustomerId(),
                                order.getId(),
                                request.voucherCode(),
                                quote.grossShippingFee()
                        )
                );

        order.applyVoucherDiscount(
                redemption.voucherCode(),
                redemption.discountAmount(),
                redemption.payableShippingFee()
        );
    }

    private void prepareOnlineShippingFeePayment(Order order) {
        if (order.getShippingFeePaymentMethod()
                != ShippingFeePaymentMethod.ONLINE) {
            return;
        }

        long shippingFeeAmount = order.getPayableShippingFee();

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

}
